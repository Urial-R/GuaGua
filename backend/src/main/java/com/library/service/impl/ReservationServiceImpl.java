package com.library.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.library.common.BusinessException;
import com.library.common.Result;
import com.library.entity.*;
import com.library.mapper.*;
import com.library.service.ReservationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Service
public class ReservationServiceImpl extends ServiceImpl<ReservationMapper, Reservation> implements ReservationService {

    @Autowired
    private SeatMapper seatMapper;

    @Autowired
    private StudentMapper studentMapper;

    @Autowired
    private ZoneMapper zoneMapper;

    @Autowired
    private ReservationMemberMapper reservationMemberMapper;

    @Autowired
    private ViolationMapper violationMapper;

    @Autowired
    private MessageMapper messageMapper;

    @Autowired
    private SystemConfigMapper systemConfigMapper;

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    private int getConfigInt(String key, int defaultVal) {
        SystemConfig config = systemConfigMapper.selectOne(new LambdaQueryWrapper<SystemConfig>()
                .eq(SystemConfig::getConfigKey, key));
        if (config != null) {
            try { return Integer.parseInt(config.getConfigValue()); } catch (NumberFormatException e) { return defaultVal; }
        }
        return defaultVal;
    }

    private boolean isIdempotent(String idempotencyKey) {
        String lockKey = "idempotent:" + idempotencyKey;
        Boolean success = redisTemplate.opsForValue().setIfAbsent(lockKey, "1", 24, TimeUnit.HOURS);
        return Boolean.TRUE.equals(success);
    }

    @Override
    @Transactional
    public Result<Map<String, Object>> createReservation(Long studentId, Long seatId, LocalDateTime startTime, LocalDateTime endTime, String idempotencyKey, List<Long> memberIds) {
        // Step 1: 幂等校验
        if (idempotencyKey != null && !idempotencyKey.isEmpty()) {
            Reservation existRes = getOne(new LambdaQueryWrapper<Reservation>()
                    .eq(Reservation::getIdempotencyKey, idempotencyKey));
            if (existRes != null) {
                Map<String, Object> data = new HashMap<>();
                data.put("id", existRes.getId());
                data.put("status", existRes.getStatus());
                return Result.ok("重复请求", data);
            }
            if (!isIdempotent(idempotencyKey)) {
                throw new BusinessException("请勿重复提交");
            }
        }

        // Step 2: 学生状态校验
        Student student = studentMapper.selectById(studentId);
        if (student == null || "banned".equals(student.getStatus())) {
            throw new BusinessException("账号已被封禁，无法预约");
        }

        // Step 3: 座位校验
        Seat seat = seatMapper.selectById(seatId);
        if (seat == null) throw new BusinessException("座位不存在");
        if ("maint".equals(seat.getStatus()) || "disabled".equals(seat.getStatus())) {
            throw new BusinessException("该座位不可预约");
        }

        // Step 4: 时间合法性
        LocalDateTime now = LocalDateTime.now();
        if (startTime.isBefore(now)) throw new BusinessException("预约开始时间不能早于当前时间");
        if (endTime.isBefore(startTime)) throw new BusinessException("结束时间不能早于开始时间");

        int maxReserveHours = getConfigInt("max_reserve_hours", 4);
        if (Duration.between(startTime, endTime).toHours() > maxReserveHours) {
            throw new BusinessException("单次预约最长" + maxReserveHours + "小时");
        }

        int maxAdvanceDays = getConfigInt("max_advance_days", 7);
        if (startTime.toLocalDate().isAfter(LocalDate.now().plusDays(maxAdvanceDays))) {
            throw new BusinessException("最多提前" + maxAdvanceDays + "天预约");
        }

        // Step 5: 时间槽对齐
        int slotMinutes = getConfigInt("time_slot_minutes", 30);
        if (startTime.getMinute() % slotMinutes != 0 || endTime.getMinute() % slotMinutes != 0) {
            throw new BusinessException("预约时间必须对齐" + slotMinutes + "分钟时间槽");
        }

        // Step 6: 时间冲突检测
        List<Reservation> conflicts = lambdaQuery()
                .eq(Reservation::getSeatId, seatId)
                .in(Reservation::getStatus, "pending", "checked_in")
                .lt(Reservation::getStartTime, endTime)
                .gt(Reservation::getEndTime, startTime)
                .list();
        if (!conflicts.isEmpty()) {
            throw new BusinessException("该时间段已被预约");
        }

        // Step 7: 同一学生时间冲突
        List<Reservation> selfConflicts = lambdaQuery()
                .eq(Reservation::getStudentId, studentId)
                .in(Reservation::getStatus, "pending", "checked_in")
                .lt(Reservation::getStartTime, endTime)
                .gt(Reservation::getEndTime, startTime)
                .list();
        if (!selfConflicts.isEmpty()) {
            throw new BusinessException("您在该时间段已有其他预约");
        }

        // Step 8: 同时预约数限制
        long activeCount = lambdaQuery()
                .eq(Reservation::getStudentId, studentId)
                .in(Reservation::getStatus, "pending", "checked_in")
                .count();
        if (activeCount >= student.getMaxReserveCount()) {
            throw new BusinessException("已达到最大同时预约数(" + student.getMaxReserveCount() + ")");
        }

        // Step 9: 研讨室最低人数校验
        Zone zone = zoneMapper.selectById(seat.getZoneId());
        if (zone != null && "study_room".equals(zone.getType())) {
            int minPeople = zone.getMinPeople();
            int memberCount = (memberIds != null ? memberIds.size() : 0) + 1; // +1 for creator
            if (memberCount < minPeople) {
                throw new BusinessException("研讨室最少需要" + minPeople + "人");
            }
        }

        // Step 10: 频繁取消检查 (realtime)
        LocalDateTime sevenDaysAgo = now.minusDays(7);
        long recentCancelCount = lambdaQuery()
                .eq(Reservation::getStudentId, studentId)
                .eq(Reservation::getStatus, "cancelled")
                .ge(Reservation::getCreateTime, sevenDaysAgo)
                .count();
        if (recentCancelCount > 5) {
            int noShowPoints = getConfigInt("no_show_points", 5);
            Violation v = new Violation();
            v.setStudentId(studentId);
            v.setReason("近7天频繁取消（" + recentCancelCount + "次）");
            v.setDeductionPoints(noShowPoints);
            v.setAdminId(0L);
            violationMapper.insert(v);

            student.setCreditScore(Math.max(0, student.getCreditScore() - noShowPoints));
            studentMapper.updateById(student);

            Message msg = new Message();
            msg.setStudentId(studentId);
            msg.setTitle("频繁取消提醒");
            msg.setContent("您近7天内已取消" + recentCancelCount + "次预约，本次预约已扣" + noShowPoints + "分信用分。");
            msg.setType("violation");
            msg.setIsRead(0);
            messageMapper.insert(msg);
        }

        // 创建预约
        Reservation reservation = new Reservation();
        reservation.setSeatId(seatId);
        reservation.setStudentId(studentId);
        reservation.setStartTime(startTime);
        reservation.setEndTime(endTime);
        reservation.setStatus("pending");
        reservation.setIdempotencyKey(idempotencyKey != null ? idempotencyKey : UUID.randomUUID().toString());
        save(reservation);

        // 成员添加
        if (memberIds != null && !memberIds.isEmpty()) {
            for (Long memberId : memberIds) {
                ReservationMember member = new ReservationMember();
                member.setReservationId(reservation.getId());
                member.setStudentId(memberId);
                member.setStatus("pending");
                reservationMemberMapper.insert(member);
            }
            // 创建者也加入成员表
            ReservationMember creator = new ReservationMember();
            creator.setReservationId(reservation.getId());
            creator.setStudentId(studentId);
            creator.setStatus("confirmed");
            reservationMemberMapper.insert(creator);
        }

        Map<String, Object> data = new HashMap<>();
        data.put("id", reservation.getId());
        data.put("status", reservation.getStatus());
        return Result.ok(data);
    }

    @Override
    @Transactional
    public Result<?> checkin(Long reservationId, Long studentId) {
        Reservation reservation = getById(reservationId);
        if (reservation == null) throw new BusinessException("预约不存在");
        if (!reservation.getStudentId().equals(studentId)) throw new BusinessException("只能签到自己的预约");
        if (!"pending".equals(reservation.getStatus())) throw new BusinessException("当前状态不可签到");

        int graceMinutes = getConfigInt("sign_in_grace_minutes", 15);
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime deadline = reservation.getStartTime().plusMinutes(graceMinutes);

        if (now.isAfter(deadline)) {
            // 超时自动取消
            reservation.setStatus("auto_cancelled");
            reservation.setAutoCancelReason("超时未签到");
            updateById(reservation);

            int noShowPoints = getConfigInt("no_show_points", 5);
            Student student = studentMapper.selectById(studentId);
            if (student != null) {
                Violation v = new Violation();
                v.setStudentId(studentId);
                v.setReservationId(reservationId);
                v.setReason("未按时签到");
                v.setDeductionPoints(noShowPoints);
                v.setAdminId(0L);
                violationMapper.insert(v);

                student.setCreditScore(Math.max(0, student.getCreditScore() - noShowPoints));
                studentMapper.updateById(student);
            }

            throw new BusinessException("签到已超时，预约已自动取消，扣除" + noShowPoints + "分信用分");
        }

        reservation.setStatus("checked_in");
        reservation.setSignInTime(now);
        updateById(reservation);
        return Result.ok();
    }

    @Override
    @Transactional
    public Result<?> cancel(Long reservationId, Long studentId) {
        Reservation reservation = getById(reservationId);
        if (reservation == null) throw new BusinessException("预约不存在");
        if (!reservation.getStudentId().equals(studentId)) throw new BusinessException("只能取消自己的预约");
        if (!"pending".equals(reservation.getStatus()) && !"checked_in".equals(reservation.getStatus())) {
            throw new BusinessException("当前状态不可取消");
        }

        reservation.setStatus("cancelled");
        updateById(reservation);

        // 释放座位资源：无需额外操作，状态变更即可
        return Result.ok();
    }

    @Override
    @Transactional
    public Result<?> extend(Long reservationId, Long studentId, int extendMinutes, String idempotencyKey) {
        if (idempotencyKey != null && !idempotencyKey.isEmpty()) {
            if (!isIdempotent(idempotencyKey)) {
                throw new BusinessException("请勿重复提交");
            }
        }

        Reservation reservation = getById(reservationId);
        if (reservation == null) throw new BusinessException("预约不存在");
        if (!reservation.getStudentId().equals(studentId)) throw new BusinessException("只能续座自己的预约");
        if (!"checked_in".equals(reservation.getStatus())) throw new BusinessException("只有已签到的预约才能续座");

        int maxExtend = getConfigInt("extend_max_minutes", 60);
        if (extendMinutes > maxExtend) throw new BusinessException("续座最长" + maxExtend + "分钟");

        LocalDateTime newEndTime = reservation.getEndTime().plusMinutes(extendMinutes);

        // 冲突检测
        List<Reservation> conflicts = lambdaQuery()
                .eq(Reservation::getSeatId, reservation.getSeatId())
                .in(Reservation::getStatus, "pending", "checked_in")
                .ne(Reservation::getId, reservationId)
                .lt(Reservation::getStartTime, newEndTime)
                .gt(Reservation::getEndTime, reservation.getEndTime())
                .list();
        if (!conflicts.isEmpty()) throw new BusinessException("续座时间段与后续预约冲突");

        reservation.setEndTime(newEndTime);
        updateById(reservation);
        return Result.ok();
    }

    @Override
    @Transactional
    public Result<?> confirmMember(Long memberId, Long studentId) {
        ReservationMember member = reservationMemberMapper.selectById(memberId);
        if (member == null) throw new BusinessException("成员记录不存在");
        if (!member.getStudentId().equals(studentId)) throw new BusinessException("只能确认自己的参与");

        if ("confirmed".equals(member.getStatus())) {
            return Result.ok("已确认参与");
        }

        member.setStatus("confirmed");
        reservationMemberMapper.updateById(member);

        // Check if the reservation still exists and is active
        Reservation reservation = getById(member.getReservationId());
        if (reservation != null) {
            Message msg = new Message();
            msg.setStudentId(reservation.getStudentId());
            msg.setTitle("研讨室成员确认");
            msg.setContent("成员已确认参与您的研讨室预约。");
            msg.setType("reservation");
            msg.setIsRead(0);
            messageMapper.insert(msg);
        }

        return Result.ok();
    }

    @Override
    public List<Reservation> getMyReservations(Long studentId) {
        List<Reservation> list = lambdaQuery()
                .eq(Reservation::getStudentId, studentId)
                .orderByDesc(Reservation::getCreateTime)
                .list();

        // 填充座位信息
        Set<Long> seatIds = list.stream().map(Reservation::getSeatId).collect(Collectors.toSet());
        if (!seatIds.isEmpty()) {
            Map<Long, Seat> seatMap = seatMapper.selectBatchIds(seatIds).stream()
                    .collect(Collectors.toMap(Seat::getId, s -> s));
            Set<Long> zoneIds = seatMap.values().stream().map(Seat::getZoneId).collect(Collectors.toSet());
            Map<Long, Zone> zoneMap = zoneMapper.selectBatchIds(zoneIds).stream()
                    .collect(Collectors.toMap(Zone::getId, z -> z));

            for (Reservation r : list) {
                Seat s = seatMap.get(r.getSeatId());
                if (s != null) {
                    r.setSeatNumber(s.getSeatNumber());
                    Zone z = zoneMap.get(s.getZoneId());
                    if (z != null) {
                        r.setZoneName(z.getName());
                        r.setFloor(z.getFloor());
                    }
                }
            }
        }
        return list;
    }

    @Override
    public List<Reservation> getAllReservations(Integer page, Integer size, String status, Long seatId, Long studentId) {
        LambdaQueryWrapper<Reservation> wrapper = new LambdaQueryWrapper<>();
        if (status != null && !status.isEmpty()) wrapper.eq(Reservation::getStatus, status);
        if (seatId != null) wrapper.eq(Reservation::getSeatId, seatId);
        if (studentId != null) wrapper.eq(Reservation::getStudentId, studentId);
        wrapper.orderByDesc(Reservation::getCreateTime);

        Page<Reservation> pageResult = page(new Page<>(page != null ? page : 1, size != null ? size : 20), wrapper);

        // 填充信息
        Set<Long> seatIds = pageResult.getRecords().stream().map(Reservation::getSeatId).collect(Collectors.toSet());
        Set<Long> studentIds = pageResult.getRecords().stream().map(Reservation::getStudentId).collect(Collectors.toSet());
        if (!seatIds.isEmpty()) {
            Map<Long, Seat> seatMap = seatMapper.selectBatchIds(seatIds).stream()
                    .collect(Collectors.toMap(Seat::getId, s -> s));
            Map<Long, Student> studentMap = studentMapper.selectBatchIds(studentIds).stream()
                    .collect(Collectors.toMap(Student::getId, s -> s));
            Set<Long> zoneIds = seatMap.values().stream().map(Seat::getZoneId).collect(Collectors.toSet());
            Map<Long, Zone> zoneMap = zoneMapper.selectBatchIds(zoneIds).stream()
                    .collect(Collectors.toMap(Zone::getId, z -> z));

            for (Reservation r : pageResult.getRecords()) {
                Seat s = seatMap.get(r.getSeatId());
                if (s != null) {
                    r.setSeatNumber(s.getSeatNumber());
                    Zone z = zoneMap.get(s.getZoneId());
                    if (z != null) { r.setZoneName(z.getName()); r.setFloor(z.getFloor()); }
                }
                Student stu = studentMap.get(r.getStudentId());
                if (stu != null) { r.setStudentName(stu.getName()); r.setStudentNo(stu.getStudentNo()); }
            }
        }
        return pageResult.getRecords();
    }
}
