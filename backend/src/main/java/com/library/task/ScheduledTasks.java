package com.library.task;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.library.entity.*;
import com.library.mapper.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Slf4j
@Component
public class ScheduledTasks {

    @Autowired
    private ReservationMapper reservationMapper;

    @Autowired
    private ReservationMemberMapper reservationMemberMapper;

    @Autowired
    private StudentMapper studentMapper;

    @Autowired
    private ViolationMapper violationMapper;

    @Autowired
    private MessageMapper messageMapper;

    @Autowired
    private ZoneMapper zoneMapper;

    @Autowired
    private SystemConfigMapper systemConfigMapper;

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    // Inject SeatMapper directly — the previous workaround is no longer needed
    @Autowired
    private SeatMapper seatMapper;

    private int getConfigInt(String key, int defaultVal) {
        SystemConfig config = systemConfigMapper.selectOne(new LambdaQueryWrapper<SystemConfig>()
                .eq(SystemConfig::getConfigKey, key));
        if (config != null) {
            try { return Integer.parseInt(config.getConfigValue()); } catch (NumberFormatException e) { return defaultVal; }
        }
        return defaultVal;
    }

    private boolean tryLock(String lockKey) {
        return Boolean.TRUE.equals(redisTemplate.opsForValue().setIfAbsent(lockKey, "1", 120, TimeUnit.SECONDS));
    }

    private void unlock(String lockKey) {
        redisTemplate.delete(lockKey);
    }

    // 1. 超时未签到自动释放 — 每分钟
    @Scheduled(cron = "0 * * * * ?")
    public void autoCancelNoShow() {
        String lockKey = "task:auto_cancel_noshow";
        if (!tryLock(lockKey)) return;
        try {
            int graceMinutes = getConfigInt("sign_in_grace_minutes", 15);
            LocalDateTime deadline = LocalDateTime.now().minusMinutes(graceMinutes);

            List<Reservation> list = reservationMapper.selectList(new LambdaQueryWrapper<Reservation>()
                    .eq(Reservation::getStatus, "pending")
                    .le(Reservation::getStartTime, deadline));

            int noShowPoints = getConfigInt("no_show_points", 5);
            for (Reservation r : list) {
                try {
                    r.setStatus("auto_cancelled");
                    r.setAutoCancelReason("超时未签到，系统自动取消");
                    reservationMapper.updateById(r);

                    Student student = studentMapper.selectById(r.getStudentId());
                    if (student != null) {
                        Violation v = new Violation();
                        v.setStudentId(r.getStudentId());
                        v.setReservationId(r.getId());
                        v.setReason("未按时签到（系统自动检测）");
                        v.setDeductionPoints(noShowPoints);
                        v.setAdminId(0L);
                        violationMapper.insert(v);

                        student.setCreditScore(Math.max(0, student.getCreditScore() - noShowPoints));
                        studentMapper.updateById(student);

                        Message msg = new Message();
                        msg.setStudentId(r.getStudentId());
                        msg.setTitle("预约自动取消通知");
                        msg.setContent("您的预约（座位" + r.getSeatId() + "）因超时未签到已被自动取消，扣除" + noShowPoints + "分信用分。");
                        msg.setType("reservation");
                        msg.setIsRead(0);
                        messageMapper.insert(msg);
                    }
                } catch (Exception e) {
                    log.error("auto cancel no-show failed for reservation {}", r.getId(), e);
                }
            }
        } finally {
            unlock(lockKey);
        }
    }

    // 2. 预约自动完成 — 每分钟
    @Scheduled(cron = "0 * * * * ?")
    public void autoCompleteReservations() {
        String lockKey = "task:auto_complete";
        if (!tryLock(lockKey)) return;
        try {
            List<Reservation> list = reservationMapper.selectList(new LambdaQueryWrapper<Reservation>()
                    .eq(Reservation::getStatus, "checked_in")
                    .le(Reservation::getEndTime, LocalDateTime.now()));

            for (Reservation r : list) {
                try {
                    r.setStatus("completed");
                    reservationMapper.updateById(r);
                } catch (Exception e) {
                    log.error("auto complete failed for reservation {}", r.getId(), e);
                }
            }
        } finally {
            unlock(lockKey);
        }
    }

    // 3. 研讨室最低人数检测 — 每分钟（仅检测已到开始时间的预约）
    @Scheduled(cron = "0 * * * * ?")
    public void checkStudyRoomMinPeople() {
        String lockKey = "task:study_room_check";
        if (!tryLock(lockKey)) return;
        try {
            LocalDateTime now = LocalDateTime.now();
            List<Reservation> studyRoomReservations = reservationMapper.selectList(new LambdaQueryWrapper<Reservation>()
                    .in(Reservation::getStatus, "pending", "checked_in")
                    .le(Reservation::getStartTime, now));

            for (Reservation r : studyRoomReservations) {
                try {
                    Seat seat = seatMapper.selectById(r.getSeatId());
                    if (seat == null) continue;
                    Zone zone = zoneMapper.selectById(seat.getZoneId());
                    if (zone == null || !"study_room".equals(zone.getType())) continue;

                    long confirmedCount = reservationMemberMapper.selectCount(new LambdaQueryWrapper<ReservationMember>()
                            .eq(ReservationMember::getReservationId, r.getId())
                            .eq(ReservationMember::getStatus, "confirmed"));

                    if (confirmedCount < zone.getMinPeople()) {
                        r.setStatus("auto_cancelled");
                        r.setAutoCancelReason("研讨室参与人数不足最低要求（" + zone.getMinPeople() + "人），实际确认：" + confirmedCount + "人");
                        reservationMapper.updateById(r);

                        Message msg = new Message();
                        msg.setStudentId(r.getStudentId());
                        msg.setTitle("研讨室预约自动取消");
                        msg.setContent("您的研讨室预约因参与人数不足（需" + zone.getMinPeople() + "人，实际确认" + confirmedCount + "人）已被自动取消。");
                        msg.setType("reservation");
                        msg.setIsRead(0);
                        messageMapper.insert(msg);
                    }
                } catch (Exception e) {
                    log.error("study room check failed for reservation {}", r.getId(), e);
                }
            }
        } finally {
            unlock(lockKey);
        }
    }

    // 4. 信用分周期恢复 — 每天凌晨 2:00
    @Scheduled(cron = "0 0 2 * * ?")
    public void creditRecovery() {
        String lockKey = "task:credit_recovery";
        if (!tryLock(lockKey)) return;
        try {
            int recoveryDays = getConfigInt("credit_recovery_days", 30);
            int maxScore = getConfigInt("credit_recovery_max_score", 100);

            LocalDate checkDate = LocalDate.now().minusDays(recoveryDays);
            List<Student> students = studentMapper.selectList(new LambdaQueryWrapper<Student>()
                    .lt(Student::getCreditScore, maxScore)
                    .eq(Student::getStatus, "normal"));

            for (Student student : students) {
                try {
                    long recentViolations = violationMapper.selectCount(new LambdaQueryWrapper<Violation>()
                            .eq(Violation::getStudentId, student.getId())
                            .ge(Violation::getCreateTime, checkDate.atStartOfDay()));

                    if (recentViolations == 0) {
                        int newScore = Math.min(maxScore, student.getCreditScore() + 2);
                        student.setCreditScore(newScore);
                        studentMapper.updateById(student);
                    }
                } catch (Exception e) {
                    log.error("credit recovery failed for student {}", student.getId(), e);
                }
            }
        } finally {
            unlock(lockKey);
        }
    }
}
