-- ============================================================
-- Library Seat Reservation System — Seed Data
-- ~900 seats + 2 admins + 50 students
-- ============================================================

USE library_seat;

-- ============================================================
-- 1. Admins (password: admin123)
-- ============================================================
INSERT INTO admin (username, password, name, role, phone, status) VALUES
('admin',     '$2a$10$GQEPX99dTaz8QczY5YqVv.DsucaB7WOW/QK94HD8UVXQp70fYIoHy', 'Super Admin', 'super',  '13800000001', 1),
('librarian', '$2a$10$GQEPX99dTaz8QczY5YqVv.DsucaB7WOW/QK94HD8UVXQp70fYIoHy', 'Librarian',  'normal', '13800000002', 1);

-- ============================================================
-- 2. Test Students (password: 123456)
-- ============================================================
DELIMITER //
CREATE PROCEDURE seed_students()
BEGIN
    DECLARE i INT DEFAULT 1;
    WHILE i <= 50 DO
        INSERT INTO student (student_no, name, password, phone, email, status, max_reserve_count, credit_score)
        VALUES (
            CONCAT('202400', LPAD(i, 4, '0')),
            CONCAT('Student', i),
            '$2a$10$ewjELUDhXif91JnzK2ruqOCeOeoi3CP4J4U30jKjmHHveUJqzrDiy',
            CONCAT('1390000', LPAD(i, 4, '0')),
            CONCAT('student', i, '@library.edu'),
            'normal', 3, 100
        );
        SET i = i + 1;
    END WHILE;
END //
DELIMITER ;

CALL seed_students();
DROP PROCEDURE IF EXISTS seed_students;

-- ============================================================
-- 3. Zones (11 zones, 4 floors)
-- ============================================================
INSERT INTO zone (name, floor, type, min_people, description, status) VALUES
('Hall Study Area',     1, 'normal',      1, '1F Open study area',              1),
('Digital Reading Area',1, 'normal',      1, '1F Digital reading area',          1),
('Humanities Area',     2, 'normal',      1, '2F Humanities reading area',       1),
('Periodicals Area',    2, 'normal',      1, '2F Newspapers & periodicals',      1),
('2F Study Area',       2, 'normal',      1, '2F Self-study area',               1),
('Science Area',        3, 'normal',      1, '3F Natural sciences reading area', 1),
('Foreign Books Area',  3, 'normal',      1, '3F Foreign books reading area',    1),
('3F Study Area',       3, 'normal',      1, '3F Self-study area',               1),
('Ancient Books Area',  4, 'normal',      1, '4F Ancient books reading area',    1),
('Study Rooms',         4, 'study_room',  4, '4F Study rooms (5 rooms x 8 seats)',1),
('4F Study Area',       4, 'normal',      1, '4F Self-study area',               1);

-- ============================================================
-- 4. Seat batch generation
-- ============================================================
DELIMITER //
CREATE PROCEDURE seed_seats(
    IN p_zone_id BIGINT,
    IN p_rows INT,
    IN p_cols INT,
    IN p_is_study_room TINYINT
)
BEGIN
    DECLARE r INT DEFAULT 1;
    DECLARE c INT DEFAULT 1;
    DECLARE v_has_power TINYINT;
    DECLARE v_has_lamp TINYINT;
    DECLARE v_is_window TINYINT;
    DECLARE v_seat_type VARCHAR(20);
    DECLARE v_status VARCHAR(20);
    DECLARE v_seat_number VARCHAR(16);
    DECLARE v_room_num INT DEFAULT 1;
    DECLARE v_seat_in_room INT DEFAULT 1;

    WHILE r <= p_rows DO
        SET c = 1;
        WHILE c <= p_cols DO
            SET v_has_lamp = IF(RAND() < 0.6, 1, 0);
            SET v_seat_type = CASE
                WHEN RAND() < 0.90 THEN 'single'
                WHEN RAND() < 0.98 THEN 'double'
                ELSE 'carrel'
            END;
            SET v_status = CASE
                WHEN RAND() < 0.90 THEN 'active'
                WHEN RAND() < 0.98 THEN 'maint'
                ELSE 'disabled'
            END;

            IF p_zone_id IN (1,2,3,4) THEN
                SET v_has_power = IF(RAND() < 0.5, 1, 0);
            ELSE
                SET v_has_power = IF(RAND() < 0.9, 1, 0);
            END IF;

            SET v_is_window = IF(c = 1 OR c = p_cols OR RAND() < 0.3, 1, 0);

            IF p_is_study_room = 1 THEN
                SET v_seat_number = CONCAT('S', p_zone_id, '-R', v_room_num, '-', v_seat_in_room);
                SET v_seat_in_room = v_seat_in_room + 1;
                IF v_seat_in_room > 8 THEN
                    SET v_seat_in_room = 1;
                    SET v_room_num = v_room_num + 1;
                END IF;
            ELSE
                SET v_seat_number = CONCAT('S', p_zone_id, '-', LPAD(r, 2, '0'), LPAD(c, 2, '0'));
            END IF;

            INSERT INTO seat (zone_id, seat_number, row_num, col_num, has_power, has_lamp, is_window, seat_type, status, qr_code)
            VALUES (p_zone_id, v_seat_number, r, c, v_has_power, v_has_lamp, v_is_window, v_seat_type, v_status, v_seat_number);

            SET c = c + 1;
        END WHILE;
        SET r = r + 1;
    END WHILE;
END //
DELIMITER ;

-- 1F
CALL seed_seats(1, 10, 10, 0);
CALL seed_seats(2, 5, 10, 0);
-- 2F
CALL seed_seats(3, 10, 10, 0);
CALL seed_seats(4, 5, 10, 0);
CALL seed_seats(5, 10, 10, 0);
-- 3F
CALL seed_seats(6, 10, 10, 0);
CALL seed_seats(7, 10, 10, 0);
CALL seed_seats(8, 10, 10, 0);
-- 4F
CALL seed_seats(9, 8, 10, 0);
CALL seed_seats(10, 1, 5, 1);
CALL seed_seats(11, 8, 10, 0);

DROP PROCEDURE IF EXISTS seed_seats;


-- ============================================================
-- 5. Announcements (公告)
-- ============================================================
INSERT INTO announcement (title, content, is_pinned, status, admin_id) VALUES
('图书馆暑期开放时间调整通知', '自7月1日起，图书馆开放时间调整为 08:00–22:30，周末正常开放。请同学们合理安排学习时间。', 1, 'published', 1),
('关于禁止占座行为的公告', '近期发现部分同学长时间占座却不到场签到，严重影响其他同学正常使用。即日起，系统将严格执行超时自动释放规则，连续违规将扣除信用分。', 1, 'published', 2),
('四楼研讨室使用须知', '研讨室最低参与人数为4人，预约成功后请在开始时间前确认成员参与。成员不足将被自动取消，请提前协调好组员。', 0, 'published', 1),
('系统维护通知', '本周六凌晨 2:00–4:00 进行系统升级维护，届时预约功能将暂停使用。已创建的预约不受影响。', 0, 'published', 2),
('期末考试季座位预约提醒', '考试季座位紧张，建议提前3天预约。每人最多同时预约3个时段，请合理规划。', 0, 'published', 1),
('寒假闭馆通知（草稿）', '图书馆将于1月20日至2月10日闭馆，期间所有座位暂停预约。', 0, 'draft', 2);

-- ============================================================
-- 6. Reservations (预约) — 200 records
-- ============================================================
DELIMITER //
CREATE PROCEDURE seed_reservations()
BEGIN
    DECLARE i INT DEFAULT 1;
    DECLARE v_seat_id BIGINT;
    DECLARE v_student_id BIGINT;
    DECLARE v_start DATETIME;
    DECLARE v_end DATETIME;
    DECLARE v_status VARCHAR(30);
    DECLARE v_signed DATETIME;

    WHILE i <= 200 DO
        SET v_seat_id = FLOOR(1 + RAND() * 900);
        SET v_student_id = FLOOR(1 + RAND() * 50);

        SET v_start = DATE_ADD(NOW(), INTERVAL FLOOR(RAND() * 7 - 3) DAY);
        SET v_start = DATE_ADD(v_start, INTERVAL (8 + FLOOR(RAND() * 12)) HOUR);
        SET v_start = DATE_ADD(v_start, INTERVAL (FLOOR(RAND() * 2) * 30) MINUTE);
        SET v_end = DATE_ADD(v_start, INTERVAL (1 + FLOOR(RAND() * 4)) HOUR);

        SET v_status = CASE
            WHEN RAND() < 0.15 THEN 'checked_in'
            WHEN RAND() < 0.30 THEN 'pending'
            WHEN RAND() < 0.55 THEN 'completed'
            WHEN RAND() < 0.75 THEN 'cancelled'
            ELSE 'auto_cancelled'
        END;

        IF v_status IN ('checked_in', 'completed') THEN SET v_signed = v_start;
        ELSE SET v_signed = NULL;
        END IF;

        INSERT IGNORE INTO reservation (seat_id, student_id, start_time, end_time, status, sign_in_time, idempotency_key)
        VALUES (v_seat_id, v_student_id, v_start, v_end, v_status, v_signed, CONCAT('seed-res-', i, '-', UNIX_TIMESTAMP()));

        SET i = i + 1;
    END WHILE;
END //
DELIMITER ;
CALL seed_reservations();
DROP PROCEDURE IF EXISTS seed_reservations;

-- ============================================================
-- 7. Favorites (收藏) — 120 records
-- ============================================================
DELIMITER //
CREATE PROCEDURE seed_favorites()
BEGIN
    DECLARE i INT DEFAULT 1;
    DECLARE v_student_id BIGINT;
    DECLARE v_seat_id BIGINT;
    WHILE i <= 120 DO
        SET v_student_id = FLOOR(1 + RAND() * 50);
        SET v_seat_id = FLOOR(1 + RAND() * 900);
        INSERT IGNORE INTO favorite (student_id, seat_id) VALUES (v_student_id, v_seat_id);
        SET i = i + 1;
    END WHILE;
END //
DELIMITER ;
CALL seed_favorites();
DROP PROCEDURE IF EXISTS seed_favorites;

-- ============================================================
-- 8. Messages (消息) — 150 records
-- ============================================================
DELIMITER //
CREATE PROCEDURE seed_messages()
BEGIN
    DECLARE i INT DEFAULT 1;
    DECLARE v_student_id BIGINT;
    DECLARE v_type VARCHAR(30);
    DECLARE v_title VARCHAR(256);
    DECLARE v_content TEXT;
    DECLARE v_read TINYINT;

    DECLARE msg_types CURSOR FOR
        SELECT 'system' AS tp, '系统公告' AS t, '图书馆有新的公告发布，请及时查看。' AS c
        UNION SELECT 'reservation', '预约成功通知', '您已成功预约座位，请在开始时间前15分钟内完成签到。'
        UNION SELECT 'reservation', '预约即将开始', '您的预约将在30分钟后开始，请准时到达并签到。'
        UNION SELECT 'reservation', '签到成功', '您已成功签到，座位已确认。祝您学习愉快！'
        UNION SELECT 'reservation', '预约自动取消', '您因超时未签到，预约已被自动取消，扣除信用分5分。'
        UNION SELECT 'violation', '违规提醒', '您有新的违规记录，请及时查看详情。'
        UNION SELECT 'report', '举报处理结果', '您提交的举报已被处理，感谢您的监督。'
        UNION SELECT 'report', '被举报通知', '您的预约被同学举报，经核实属实，扣除信用分10分。'
        UNION SELECT 'reservation', '研讨室预约提醒', '您预约的研讨室最低需4人参与，请及时确认成员。'
        UNION SELECT 'system', '信用分恢复', '恭喜！您的信用分已自动恢复2分，请继续保持。';

    DECLARE done INT DEFAULT FALSE;
    DECLARE CONTINUE HANDLER FOR NOT FOUND SET done = TRUE;

    OPEN msg_types;

    WHILE i <= 150 DO
        SET v_student_id = FLOOR(1 + RAND() * 50);
        SET v_read = IF(RAND() < 0.5, 1, 0);

        FETCH msg_types INTO v_type, v_title, v_content;
        IF done THEN
            CLOSE msg_types;
            OPEN msg_types;
            SET done = FALSE;
            FETCH msg_types INTO v_type, v_title, v_content;
        END IF;

        INSERT INTO message (student_id, title, content, type, is_read)
        VALUES (v_student_id, v_title, CONCAT(v_content, ' 【#', i, '】'), v_type, v_read);
        SET i = i + 1;
    END WHILE;

    CLOSE msg_types;
END //
DELIMITER ;
CALL seed_messages();
DROP PROCEDURE IF EXISTS seed_messages;

-- ============================================================
-- 9. Violations (违规) — 80 records
-- ============================================================
DELIMITER //
CREATE PROCEDURE seed_violations()
BEGIN
    DECLARE i INT DEFAULT 1;
    DECLARE v_student_id BIGINT;
    DECLARE v_res_id BIGINT;
    DECLARE v_admin_id BIGINT;
    DECLARE v_reason VARCHAR(256);
    DECLARE v_points INT;

    DECLARE reasons CURSOR FOR
        SELECT '未按时签到' AS r, 5 AS p
        UNION SELECT '被举报核实：占座不使用', 10
        UNION SELECT '被举报核实：大声喧哗', 10
        UNION SELECT '频繁取消预约（7天内超过5次）', 5
        UNION SELECT '超时未签到（系统自动检测）', 5
        UNION SELECT '违反图书馆管理规定', 15;

    DECLARE done INT DEFAULT FALSE;
    DECLARE CONTINUE HANDLER FOR NOT FOUND SET done = TRUE;

    OPEN reasons;

    WHILE i <= 80 DO
        SET v_student_id = FLOOR(1 + RAND() * 50);
        SET v_res_id = FLOOR(1 + RAND() * 200);
        SET v_admin_id = IF(RAND() < 0.6, 0, FLOOR(1 + RAND() * 2));

        FETCH reasons INTO v_reason, v_points;
        IF done THEN
            CLOSE reasons;
            OPEN reasons;
            SET done = FALSE;
            FETCH reasons INTO v_reason, v_points;
        END IF;

        INSERT INTO violation (student_id, reservation_id, reason, deduction_points, admin_id)
        VALUES (v_student_id, v_res_id, v_reason, v_points, v_admin_id);

        UPDATE student SET credit_score = GREATEST(0, credit_score - v_points) WHERE id = v_student_id;

        SET i = i + 1;
    END WHILE;

    CLOSE reasons;
END //
DELIMITER ;
CALL seed_violations();
DROP PROCEDURE IF EXISTS seed_violations;

-- ============================================================
-- 10. Reports (举报) — 40 records
-- ============================================================
DELIMITER //
CREATE PROCEDURE seed_reports()
BEGIN
    DECLARE i INT DEFAULT 1;
    DECLARE v_reporter_id BIGINT;
    DECLARE v_target_res_id BIGINT;
    DECLARE v_status VARCHAR(20);
    DECLARE v_admin_id BIGINT;
    DECLARE v_handle_time DATETIME;
    DECLARE v_handle_note VARCHAR(512);
    DECLARE v_reason VARCHAR(128);

    WHILE i <= 40 DO
        SET v_reporter_id = FLOOR(1 + RAND() * 50);
        SET v_target_res_id = FLOOR(1 + RAND() * 200);

        SET v_status = CASE
            WHEN RAND() < 0.3 THEN 'pending'
            WHEN RAND() < 0.7 THEN 'approved'
            ELSE 'rejected'
        END;

        SET v_reason = CASE
            WHEN RAND() < 0.4 THEN '占座不使用'
            WHEN RAND() < 0.7 THEN '大声喧哗影响他人'
            ELSE '损坏公共设施'
        END;

        IF v_status = 'pending' THEN
            SET v_admin_id = NULL; SET v_handle_time = NULL; SET v_handle_note = NULL;
        ELSE
            SET v_admin_id = FLOOR(1 + RAND() * 2);
            SET v_handle_time = DATE_ADD(NOW(), INTERVAL -FLOOR(RAND() * 5) DAY);
            SET v_handle_note = IF(v_status = 'approved', '经核实属实，已扣除信用分', '证据不足，不予处理');
        END IF;

        INSERT INTO report (reporter_id, target_res_id, reason, status, admin_id, handle_time, handle_note)
        VALUES (v_reporter_id, v_target_res_id, v_reason, v_status, v_admin_id, v_handle_time, v_handle_note);

        SET i = i + 1;
    END WHILE;
END //
DELIMITER ;
CALL seed_reports();
DROP PROCEDURE IF EXISTS seed_reports;

-- ============================================================
-- 11. Seat Exchanges (换座) — 25 records
-- ============================================================
DELIMITER //
CREATE PROCEDURE seed_exchanges()
BEGIN
    DECLARE i INT DEFAULT 1;
    DECLARE v_from_res_id BIGINT;
    DECLARE v_to_seat_id BIGINT;
    DECLARE v_student_id BIGINT;
    DECLARE v_status VARCHAR(20);
    DECLARE v_admin_id BIGINT;
    DECLARE v_handle_time DATETIME;
    DECLARE v_handle_note VARCHAR(512);

    WHILE i <= 25 DO
        SET v_student_id = FLOOR(1 + RAND() * 50);
        SET v_from_res_id = FLOOR(1 + RAND() * 200);
        SET v_to_seat_id = FLOOR(1 + RAND() * 900);

        SET v_status = CASE
            WHEN RAND() < 0.25 THEN 'pending'
            WHEN RAND() < 0.70 THEN 'approved'
            ELSE 'rejected'
        END;

        IF v_status = 'pending' THEN
            SET v_admin_id = NULL; SET v_handle_time = NULL; SET v_handle_note = NULL;
        ELSE
            SET v_admin_id = FLOOR(1 + RAND() * 2);
            SET v_handle_time = DATE_ADD(NOW(), INTERVAL -FLOOR(RAND() * 3) DAY);
            SET v_handle_note = IF(v_status = 'approved', '审核通过，座位已更换', '目标座位不可用，驳回');
        END IF;

        INSERT IGNORE INTO seat_exchange (from_reservation_id, to_seat_id, student_id, reason, status, admin_id, handle_time, handle_note, idempotency_key)
        VALUES (v_from_res_id, v_to_seat_id, v_student_id,
                ELT(FLOOR(1 + RAND() * 3), '想换靠窗座位', '需要电源插座', '当前位置噪音较大'),
                v_status, v_admin_id, v_handle_time, v_handle_note,
                CONCAT('seed-ex-', i, '-', UNIX_TIMESTAMP()));

        SET i = i + 1;
    END WHILE;
END //
DELIMITER ;
CALL seed_exchanges();
DROP PROCEDURE IF EXISTS seed_exchanges;

-- ============================================================
-- 12. Feedback (反馈) — 10 manual records
-- ============================================================
INSERT INTO feedback (student_id, title, content, reply, reply_time, admin_id, status) VALUES
(1,  '4楼空调温度太低', '四楼古籍区的空调温度开得太低了，坐两个小时就冷得受不了。希望调高一点。', '已联系后勤部门调整空调温度至24°C，感谢反馈。', DATE_ADD(NOW(), INTERVAL -2 DAY), 2, 'replied'),
(3,  '建议增加充电接口', '一楼的座位很多没有充电口，笔记本电脑没法长时间用。希望能加装一些。', NULL, NULL, NULL, 'pending'),
(7,  '研讨室隔音太差', '四楼研讨室隔音效果很差，隔壁讨论听得一清二楚，希望能改善。', '我们已记录此问题，将在下次装修时考虑隔音改造。', DATE_ADD(NOW(), INTERVAL -1 DAY), 1, 'replied'),
(12, '二楼灯光偏暗', '二楼报刊区的灯光偏暗，晚上看书眼睛很累。', NULL, NULL, NULL, 'pending'),
(15, '预约系统很好用', '新版预约系统比之前方便很多，座位地图一目了然。赞一个！', '感谢您的肯定，我们会继续优化服务。', DATE_ADD(NOW(), INTERVAL -5 DAY), 2, 'replied'),
(20, '希望能延长闭馆时间', '考试周期间能不能延长到23:00闭馆？很多同学都有这个需求。', '已提交学校审批，待回复后会公告通知。', DATE_ADD(NOW(), INTERVAL -3 DAY), 1, 'replied'),
(25, '有人占座打游戏', '三楼自习区经常有人占着座位打游戏，影响周围同学学习。', '已通知管理员加强巡查，发现后会按违规处理。', DATE_ADD(NOW(), INTERVAL -1 DAY), 2, 'replied'),
(8,  '签到定位不准确', '在图书馆门口签到时提示不在范围内，走了好几圈才签上。', NULL, NULL, NULL, 'pending'),
(33, '已解决-旧反馈', '之前反映的问题已自行解决。', '好的，此反馈已归档。', DATE_ADD(NOW(), INTERVAL -7 DAY), 1, 'archived'),
(42, '卫生间卫生状况', '三楼卫生间卫生状况不太好，希望能增加清洁频率。', NULL, NULL, NULL, 'pending');
