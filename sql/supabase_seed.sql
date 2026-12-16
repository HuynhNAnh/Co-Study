-- =============================================================================
-- Co-Study — Dữ liệu mẫu khởi tạo trên Supabase PostgreSQL (Idempotent)
-- Đồng bộ đầy đủ 30 tài khoản, 15 kỹ năng, kết nối, buổi học (chuỗi 4 ngày),
-- tin nhắn, đánh giá, 12 minh chứng kỹ năng, báo cáo đa trạng thái + lịch sử,
-- thông báo kiểm duyệt, cấu hình hệ thống và nhật ký quản trị.
-- =============================================================================

BEGIN;

-- 1. Cấu hình hệ thống mặc định (singleton id = 1)
INSERT INTO public.system_config (
    id, daily_invite_limit, min_study_minutes, confirm_hours,
    streak_milestone_1, streak_milestone_2, streak_milestone_3,
    partner_session_badge_count, report_deadline_hours
) VALUES (1, 10, 25, 48, 3, 7, 30, 5, 168)
ON CONFLICT (id) DO NOTHING;

-- 2. Danh mục 15 kỹ năng hệ thống
INSERT INTO public.skills (name) VALUES
    ('Kotlin'),
    ('Android XML'),
    ('SQL'),
    ('Tiếng Anh'),
    ('Thiết kế UI'),
    ('Room Database'),
    ('Jetpack Compose'),
    ('Java'),
    ('Python'),
    ('Cấu trúc dữ liệu'),
    ('Git & GitHub'),
    ('IELTS Speaking'),
    ('Figma'),
    ('Node.js'),
    ('Toán rời rạc')
ON CONFLICT (name) DO NOTHING;

-- 3. 30 tài khoản mẫu (26 Học viên gồm 1 tài khoản khóa, 2 Kiểm duyệt viên, 2 Quản trị viên)
INSERT INTO public.accounts (
    email, password, full_name, role, bio,
    share_skills, learn_skills, blocked, lock_reason, avatar_path
) VALUES
    ('anh@costudy.local',    '123456', 'Huỳnh Ngọc Anh',     'LEARNER',   'Sinh viên CNTT yêu thích lập trình Android và trao đổi kỹ năng.',                         'Kotlin, Android XML',               'SQL, Tiếng Anh',               FALSE, '', ''),
    ('binh@costudy.local',   '123456', 'Trần Phước Bình',    'LEARNER',   'Đang tìm bạn cùng luyện cơ sở dữ liệu và giao tiếp tiếng Anh.',                           'SQL, Thiết kế UI',                  'Kotlin, Room Database',        FALSE, '', ''),
    ('mod@costudy.local',    '123456', 'Bùi Tá Lanh',        'MODERATOR', 'Kiểm duyệt viên xử lý báo cáo vi phạm học tập.',                                          '',                                  '',                             FALSE, '', ''),
    ('admin@costudy.local',  '123456', 'Phạm Quản Trị Viên', 'ADMIN',     'Quản trị viên quản lý tài khoản, kỹ năng và báo cáo chuyển cấp.',                         '',                                  '',                             FALSE, '', ''),
    ('chi@costudy.local',    '123456', 'Phạm Minh Chi',      'LEARNER',   'Sinh viên năm 3 thích chia sẻ Tiếng Anh giao tiếp và Thiết kế UI.',                       'Tiếng Anh, Thiết kế UI',            'Kotlin, SQL',                  FALSE, '', ''),
    ('dung@costudy.local',   '123456', 'Đỗ Hoàng Dũng',      'LEARNER',   'Tập trung luyện Android XML và cấu trúc dữ liệu.',                                        'Android XML, Cấu trúc dữ liệu',     'Tiếng Anh, SQL',               FALSE, '', ''),
    ('hanh@costudy.local',   '123456', 'Võ Mỹ Hạnh',         'LEARNER',   'Đam mê thiết kế giao diện Figma và quản lý mã nguồn với Git.',                            'Thiết kế UI, Figma',                'Kotlin, Android XML',          FALSE, '', ''),
    ('khoa@costudy.local',   '123456', 'Lê Đăng Khoa',       'LEARNER',   'Lập trình viên Android năm 4, sẵn sàng kèm Room Database và Kotlin.',                     'Kotlin, Room Database, Git & GitHub','IELTS Speaking, Thiết kế UI', FALSE, '', ''),
    ('linh@costudy.local',   '123456', 'Nguyễn Khánh Linh',  'LEARNER',   'IELTS 7.5, muốn tìm bạn trao đổi lập trình di động và SQL cơ bản.',                       'Tiếng Anh, IELTS Speaking',         'Kotlin, SQL',                  FALSE, '', ''),
    ('minh@costudy.local',   '123456', 'Trần Nhật Minh',     'LEARNER',   'Chuyên tối ưu truy vấn SQL và xây dựng API với Node.js.',                                 'SQL, Node.js',                      'Android XML, Jetpack Compose', FALSE, '', ''),
    ('ngoc@costudy.local',   '123456', 'Huỳnh Bảo Ngọc',     'LEARNER',   'Thích thiết kế trải nghiệm người dùng di động và học lập trình Kotlin.',                  'Figma, Thiết kế UI',                'Kotlin, Jetpack Compose',      FALSE, '', ''),
    ('phuc@costudy.local',   '123456', 'Đặng Gia Phúc',      'LEARNER',   'Ôn tập Java OOP, thuật toán và muốn luyện nói tiếng Anh mỗi tối.',                        'Java, Cấu trúc dữ liệu',            'Tiếng Anh, IELTS Speaking',    FALSE, '', ''),
    ('quynh@costudy.local',  '123456', 'Bùi Như Quỳnh',      'LEARNER',   'Đam mê phân tích dữ liệu với Python và SQL Server.',                                      'Python, SQL',                       'Tiếng Anh, Git & GitHub',      FALSE, '', ''),
    ('son@costudy.local',    '123456', 'Hoàng Thái Sơn',     'LEARNER',   'Sinh viên Kỹ thuật phần mềm, mạnh về Git workflow và Jetpack Compose.',                   'Jetpack Compose, Git & GitHub',     'SQL, Node.js',                 FALSE, '', ''),
    ('thao@costudy.local',   '123456', 'Phan Phương Thảo',   'LEARNER',   'Đang chuẩn bị đồ án môn Lập trình di động, thích học nhóm đều đặn.',                      'SQL, Tiếng Anh',                    'Kotlin, Room Database',        FALSE, '', ''),
    ('trung@costudy.local',  '123456', 'Vũ Thành Trung',     'LEARNER',   'Luyện giải đề Cấu trúc dữ liệu & Toán rời rạc cho kỳ thi Olympic Tin học.',              'Cấu trúc dữ liệu, Toán rời rạc',    'Kotlin, Tiếng Anh',            FALSE, '', ''),
    ('uyen@costudy.local',   '123456', 'Ngô Tú Uyên',        'LEARNER',   'Thích kết hợp UI đẹp với code gọn gàng trên Android Studio.',                             'Thiết kế UI, Android XML',          'Room Database, SQL',           FALSE, '', ''),
    ('vy@costudy.local',     '123456', 'Đinh Thảo Vy',       'LEARNER',   'Muốn xây thói quen học mỗi ngày 45 phút cùng bạn học nghiêm túc.',                        'IELTS Speaking, Figma',             'Python, SQL',                  FALSE, '', ''),
    ('dat@costudy.local',    '123456', 'Trương Tiến Đạt',    'LEARNER',   'Đam mê backend Node.js và thiết kế cơ sở dữ liệu quan hệ.',                               'Node.js, SQL, Git & GitHub',        'Kotlin, Jetpack Compose',      FALSE, '', ''),
    ('giang@costudy.local',  '123456', 'Lý Hương Giang',     'LEARNER',   'Sinh viên năm 2 khoa CNTT, học nhanh qua trao đổi trực tiếp.',                            'Toán rời rạc, Java',                'Android XML, Thiết kế UI',     FALSE, '', ''),
    ('hieu@costudy.local',   '123456', 'Dương Minh Hiếu',    'LEARNER',   'Phát triển ứng dụng Android dùng Room, Retrofit và MVVM.',                                'Kotlin, Room Database, Android XML','Node.js, IELTS Speaking',      FALSE, '', ''),
    ('khanh@costudy.local',  '123456', 'Cao Duy Khánh',      'LEARNER',   'Chú trọng tư duy thuật toán và phân tích bài toán thực tế.',                              'Python, Cấu trúc dữ liệu',          'Jetpack Compose, Tiếng Anh',   FALSE, '', ''),
    ('lan@costudy.local',    '123456', 'Tô Ngọc Lan',        'LEARNER',   'Thiết kế prototype trên Figma và luyện thuyết trình tiếng Anh CNTT.',                     'Figma, Tiếng Anh',                  'Android XML, Git & GitHub',    FALSE, '', ''),
    ('nam@costudy.local',    '123456', 'Mai Hải Nam',        'LEARNER',   'Đang chuyển từ Java sang Kotlin và muốn làm dự án nhóm bài bản.',                         'Java, SQL',                         'Kotlin, Room Database',        FALSE, '', ''),
    ('oanh@costudy.local',   '123456', 'Hà Kiều Oanh',       'LEARNER',   'Học chuyên sâu tiếng Anh học thuật và luyện phỏng vấn thực tập.',                         'IELTS Speaking, Tiếng Anh',         'Python, Cấu trúc dữ liệu',     FALSE, '', ''),
    ('phong@costudy.local',  '123456', 'Chu Quốc Phong',     'LEARNER',   'Thích xây dựng giao diện Material 3 và tối ưu hiệu năng ứng dụng.',                       'Jetpack Compose, Android XML',      'SQL, Tiếng Anh',               FALSE, '', ''),
    ('trang@costudy.local',  '123456', 'Kiều Thu Trang',     'LEARNER',   'Sinh viên năm 3, tìm bạn học cùng giữ chuỗi 30 ngày môn SQL & Python.',                   'Python, Toán rời rạc',              'SQL, Thiết kế UI',             FALSE, '', ''),
    ('tuan@costudy.local',   '123456', 'Lâm Anh Tuấn',       'LEARNER',   'Tài khoản đang tạm khóa do vi phạm quy tắc quảng cáo.',                                   'Java',                              'Kotlin',                       TRUE,  'Gửi tin nhắn quảng cáo ngoài nội dung học tập nhiều lần', ''),
    ('mod2@costudy.local',   '123456', 'Lê Thảo Nguyên',     'MODERATOR', 'Kiểm duyệt viên phụ trách xác minh minh chứng kỹ năng và hỗ trợ học viên.',               '',                                  '',                             FALSE, '', ''),
    ('admin2@costudy.local', '123456', 'Đặng Thái Nguyên',   'ADMIN',     'Quản trị viên phụ trách cấu hình hệ thống và nhật ký vận hành.',                          '',                                  '',                             FALSE, '', '')
ON CONFLICT (email) DO NOTHING;

-- 4. Kết nối, buổi học, tin nhắn, đánh giá, minh chứng, báo cáo, thông báo và nhật ký (chỉ nạp khi bảng trống)
DO $$
DECLARE
    v_now BIGINT := (EXTRACT(EPOCH FROM NOW()) * 1000)::BIGINT;
    v_hour BIGINT := 3600000;
    v_day BIGINT := 86400000;

    v_anh BIGINT;
    v_binh BIGINT;
    v_chi BIGINT;
    v_dung BIGINT;
    v_hanh BIGINT;
    v_khoa BIGINT;
    v_linh BIGINT;
    v_minh BIGINT;
    v_phuc BIGINT;
    v_quynh BIGINT;
    v_thao BIGINT;
    v_ngoc BIGINT;
    v_son BIGINT;
    v_mod BIGINT;
    v_admin BIGINT;
    v_mod_name TEXT;
    v_admin_name TEXT;

    v_s1 BIGINT;
    v_s2 BIGINT;
    v_s3 BIGINT;
    v_s4 BIGINT;
    v_s5 BIGINT;
    v_s_peer1 BIGINT;
    v_s_peer2 BIGINT;

    v_r2 BIGINT;
    v_r3 BIGINT;
    v_r4 BIGINT;
    v_r5 BIGINT;
    v_r6 BIGINT;
    v_r_new BIGINT;
    v_r_extra_new BIGINT;
    v_r_in_rev2 BIGINT;
    v_r_need2 BIGINT;
    v_r_esc1 BIGINT;
    v_r_extra_adm BIGINT;

    v_proof_pending BIGINT;
    v_proof_extra BIGINT;
BEGIN
    SELECT id INTO v_anh FROM public.accounts WHERE email = 'anh@costudy.local';
    SELECT id INTO v_binh FROM public.accounts WHERE email = 'binh@costudy.local';
    SELECT id INTO v_chi FROM public.accounts WHERE email = 'chi@costudy.local';
    SELECT id INTO v_dung FROM public.accounts WHERE email = 'dung@costudy.local';
    SELECT id INTO v_hanh FROM public.accounts WHERE email = 'hanh@costudy.local';
    SELECT id INTO v_khoa FROM public.accounts WHERE email = 'khoa@costudy.local';
    SELECT id INTO v_linh FROM public.accounts WHERE email = 'linh@costudy.local';
    SELECT id INTO v_minh FROM public.accounts WHERE email = 'minh@costudy.local';
    SELECT id INTO v_phuc FROM public.accounts WHERE email = 'phuc@costudy.local';
    SELECT id INTO v_quynh FROM public.accounts WHERE email = 'quynh@costudy.local';
    SELECT id INTO v_thao FROM public.accounts WHERE email = 'thao@costudy.local';
    SELECT id INTO v_ngoc FROM public.accounts WHERE email = 'ngoc@costudy.local';
    SELECT id INTO v_son FROM public.accounts WHERE email = 'son@costudy.local';
    SELECT id, full_name INTO v_mod, v_mod_name FROM public.accounts WHERE email = 'mod@costudy.local';
    SELECT id, full_name INTO v_admin, v_admin_name FROM public.accounts WHERE email = 'admin@costudy.local';

    -- 4.1 Kết nối mẫu (giữ cặp anh - binh chưa kết nối để demo gửi lời mời)
    INSERT INTO public.connections (sender_id, recipient_id, status) VALUES
        (v_anh,  v_chi,   'ACCEPTED'),
        (v_anh,  v_linh,  'ACCEPTED'),
        (v_anh,  v_minh,  'ACCEPTED'),
        (v_anh,  v_khoa,  'ACCEPTED'),
        (v_thao, v_anh,   'PENDING'),
        (v_anh,  v_phuc,  'PENDING'),
        (v_binh, v_chi,   'ACCEPTED'),
        (v_dung, v_hanh,  'ACCEPTED'),
        (v_khoa, v_linh,  'ACCEPTED'),
        (v_minh, v_quynh, 'ACCEPTED'),
        (v_ngoc, v_son,   'ACCEPTED')
    ON CONFLICT (sender_id, recipient_id) DO NOTHING;

    -- 4.2 Buổi học & Đánh giá mẫu
    IF NOT EXISTS (SELECT 1 FROM public.sessions) THEN
        INSERT INTO public.sessions (owner_id, partner_id, subject, start_at, minutes, place, status)
        VALUES (v_anh, v_khoa, 'Thiết kế kiến trúc MVVM & Room Database', v_now - 6 * v_day - 2 * v_hour, 75, 'Thư viện tầng 3', 'COMPLETED')
        RETURNING id INTO v_s1;

        INSERT INTO public.sessions (owner_id, partner_id, subject, start_at, minutes, place, status)
        VALUES (v_anh, v_linh, 'Luyện hội thoại Tiếng Anh chuyên ngành', v_now - 3 * v_day - 2 * v_hour, 60, 'Google Meet', 'COMPLETED')
        RETURNING id INTO v_s2;

        INSERT INTO public.sessions (owner_id, partner_id, subject, start_at, minutes, place, status)
        VALUES (v_anh, v_chi, 'Ôn tập Kotlin & Room Database', v_now - 2 * v_day - 2 * v_hour, 60, 'Thư viện khu A', 'COMPLETED')
        RETURNING id INTO v_s3;

        INSERT INTO public.sessions (owner_id, partner_id, subject, start_at, minutes, place, status)
        VALUES (v_anh, v_minh, 'Thực hành truy vấn SQL nâng cao', v_now - 1 * v_day - 2 * v_hour, 75, 'Phòng tự học B2', 'COMPLETED')
        RETURNING id INTO v_s4;

        INSERT INTO public.sessions (owner_id, partner_id, subject, start_at, minutes, place, status)
        VALUES (v_chi, v_anh, 'Luyện phát âm & thuyết trình Tiếng Anh', v_now - 2 * v_hour, 45, 'Google Meet', 'COMPLETED')
        RETURNING id INTO v_s5;

        -- Buổi học sắp tới
        INSERT INTO public.sessions (owner_id, partner_id, subject, start_at, minutes, place, status) VALUES
            (v_anh,  v_linh, 'Luyện IELTS Speaking chủ đề Công nghệ', v_now + 1 * v_day + 2 * v_hour, 60, 'Google Meet', 'CONFIRMED'),
            (v_minh, v_anh,  'Tối ưu truy vấn JOIN & Index trong SQL', v_now + 2 * v_day + 3 * v_hour, 90, 'Thư viện khu A', 'PENDING');

        -- 2 buổi cùng ngày của Dũng (kiểm tra gộp trùng ngày UTC+7) + buổi học khác
        INSERT INTO public.sessions (owner_id, partner_id, subject, start_at, minutes, place, status)
        VALUES (v_dung, v_hanh, 'Thực hành ConstraintLayout (ca sáng)', v_now - 1 * v_day - 5 * v_hour, 60, 'Phòng tự học A1', 'COMPLETED')
        RETURNING id INTO v_s_peer1;

        INSERT INTO public.sessions (owner_id, partner_id, subject, start_at, minutes, place, status) VALUES
            (v_dung, v_hanh, 'Thực hành ViewBinding & Fragment (ca chiều)', v_now - 1 * v_day - 2 * v_hour, 60, 'Phòng tự học A1', 'COMPLETED'),
            (v_hanh, v_dung, 'Ôn tập chuẩn bị kiểm tra giữa kỳ', v_now + 6 * v_hour, 60, 'Google Meet', 'PENDING'),
            (v_binh, v_chi,  'Thiết kế giao diện Figma', v_now - 4 * v_day, 45, 'Thư viện tầng 2', 'CANCELED');

        INSERT INTO public.sessions (owner_id, partner_id, subject, start_at, minutes, place, status)
        VALUES (v_ngoc, v_son, 'Chuyển giao diện Figma sang Jetpack Compose', v_now - 2 * v_day - 4 * v_hour, 90, 'Discord Co-Study', 'COMPLETED')
        RETURNING id INTO v_s_peer2;

        -- Đánh giá mẫu
        INSERT INTO public.reviews (session_id, author_id, stars, comment) VALUES
            (v_s1,      v_anh,  4, 'Trao đổi rất rõ ràng, chuẩn bị tài liệu chu đáo.'),
            (v_s1,      v_khoa, 5, 'Ngọc Anh học rất tập trung và chia sẻ Kotlin cực kỳ dễ hiểu.'),
            (v_s2,      v_anh,  5, 'Buổi học hiệu quả, giữ đúng giờ và hỗ trợ nhiệt tình!'),
            (v_s2,      v_linh, 5, 'Ngọc Anh học rất tập trung và chia sẻ Kotlin cực kỳ dễ hiểu.'),
            (v_s3,      v_anh,  5, 'Giải thích dễ hiểu, mong sớm học tiếp buổi sau.'),
            (v_s4,      v_anh,  4, 'Trao đổi rất rõ ràng, chuẩn bị tài liệu chu đáo.'),
            (v_s5,      v_anh,  5, 'Buổi học hiệu quả, giữ đúng giờ và hỗ trợ nhiệt tình!'),
            (v_s_peer1, v_hanh, 5, 'Hoàng Dũng hướng dẫn layout XML rất chi tiết.'),
            (v_s_peer2, v_ngoc, 5, 'Thái Sơn chia sẻ kinh nghiệm Jetpack Compose siêu thực tế.')
        ON CONFLICT (session_id, author_id) DO NOTHING;
    END IF;

    -- 4.3 Tin nhắn mẫu
    IF NOT EXISTS (SELECT 1 FROM public.messages) THEN
        INSERT INTO public.messages (sender_id, recipient_id, content, created_at) VALUES
            (v_linh, v_anh,  'Chào Ngọc Anh! Tối mai 19h mình luyện IELTS Speaking qua Google Meet nhé.', v_now - 90 * 60000),
            (v_anh,  v_linh, 'Ok Linh nha, mình chuẩn bị sẵn vài câu hỏi chủ đề Mobile App rồi!',          v_now - 75 * 60000),
            (v_chi,  v_anh,  'Buổi phát âm hồi nãy vui ghê, nhớ giữ chuỗi học tập tuần này nha!',         v_now - 50 * 60000),
            (v_minh, v_anh,  'Mình vừa đề xuất lịch học SQL cuối tuần, rảnh thì xác nhận giúp mình nhé.', v_now - 25 * 60000);
    END IF;

    -- 4.4 Minh chứng kỹ năng mẫu (đủ PENDING / APPROVED / REJECTED)
    IF NOT EXISTS (SELECT 1 FROM public.skill_proofs) THEN
        INSERT INTO public.skill_proofs (learner_id, skill_name, title, evidence_detail, attachment_path, status, review_note, reviewed_by, created_at)
        VALUES (
            v_anh, 'Room Database',
            'Đồ án ứng dụng Android Kotlin + Room Migration',
            'Link GitHub đồ án môn Lập trình thiết bị di động (12 bảng, Migration 1→4) đạt điểm 9.5/10.',
            '', 'PENDING', '', '', v_now - 3 * v_hour
        ) RETURNING id INTO v_proof_pending;

        INSERT INTO public.skill_proofs (learner_id, skill_name, title, evidence_detail, attachment_path, status, review_note, reviewed_by, created_at) VALUES
            (v_anh,  'Kotlin',      'Chứng chỉ hoàn thành khóa Android Basics with Kotlin',
             'Hoàn thành toàn bộ bài thực hành Kotlin Coroutines, Flow và đạt điểm A học phần.',
             '', 'APPROVED', 'Chứng chỉ và sản phẩm thực tế rõ ràng, đủ điều kiện chia sẻ kỹ năng Kotlin.', v_mod_name, v_now - 5 * v_day),
            (v_binh, 'Kotlin',      'Bài tập lớn lập trình Android Kotlin cơ bản',
             'Bảng điểm môn Lập trình di động (8.8/10) kèm kho mã nguồn bài thực hành RecyclerView & ViewBinding.',
             '', 'PENDING', '', '', v_now - 7 * v_hour),
            (v_chi,  'Tiếng Anh',   'Chứng chỉ TOEIC 820 điểm',
             'Phiếu điểm TOEIC còn hiệu lực kèm minh chứng từng dẫn câu lạc bộ tiếng Anh sinh viên.',
             '', 'APPROVED', 'Thông tin chứng chỉ rõ ràng, hợp lệ.', v_mod_name, v_now - 2 * v_day),
            (v_binh, 'Figma',       'Ảnh chụp màn hình chưa rõ tác giả',
             'Gửi 1 ảnh giao diện nhưng chưa kèm đường dẫn Figma hoặc minh chứng sản phẩm tự thực hiện.',
             '', 'REJECTED', 'Vui lòng bổ sung link Figma hoặc ảnh chụp màn hình thiết kế có tên tài khoản của bạn.', v_mod_name, v_now - 3 * v_day);

        INSERT INTO public.skill_proofs (learner_id, skill_name, title, evidence_detail, attachment_path, status, review_note, reviewed_by, created_at)
        VALUES (
            v_dung, 'Android XML',
            'Bộ giao diện Material 3 và ConstraintLayout',
            'Đính kèm repository bài tập thiết kế 10 màn hình XML chuẩn responsive kèm ảnh chạy thực tế trên máy ảo.',
            '', 'PENDING', '', '', v_now - 80 * 60000
        ) RETURNING id INTO v_proof_extra;

        INSERT INTO public.skill_proofs (learner_id, skill_name, title, evidence_detail, attachment_path, status, review_note, reviewed_by, created_at) VALUES
            (v_hanh, 'Thiết kế UI',  'Hệ thống Design System trên Figma',
             'Link tệp Figma công khai gồm bảng màu, bộ component nút/thẻ và prototype đầy đủ 20 màn hình.',
             '', 'PENDING', '', '', v_now - 4 * v_hour),
            (v_chi,  'Kotlin',       'Bài tập lớn Room Database & LiveData',
             'Hoàn thành bài kiểm tra thực hành Kotlin 9.2/10, kèm mã nguồn CRUD đầy đủ và unit test.',
             '', 'PENDING', '', '', v_now - 5 * v_hour),
            (v_hanh, 'Tiếng Anh',    'Chứng chỉ IELTS 6.5 kỹ năng giao tiếp',
             'Ảnh chụp chứng chỉ IELTS còn thời hạn kèm nhận xét từ giảng viên hướng dẫn CLB tiếng Anh.',
             '', 'PENDING', '', '', v_now - 8 * v_hour),
            (v_hanh, 'SQL',          'Đồ án quản lý thư viện với SQLite & Room',
             'Lược đồ 8 bảng chuẩn hóa kèm tệp script truy vấn JOIN và báo cáo đạt 9.0/10.',
             '', 'PENDING', '', '', v_now - 35 * 60000),
            (v_anh,  'Git & GitHub', 'Quy trình Git Flow & Pull Request nhóm Co-Study',
             'Lịch sử quản lý nhánh, review Pull Request và xử lý xung đột trên kho GitHub đồ án nhóm.',
             '', 'PENDING', '', '', v_now - 95 * 60000),
            (v_dung, 'Kotlin',       'Bài thực hành Coroutines, LiveData & ViewModel',
             'Bài nộp thực hành đạt 8.8/10 kèm bộ Unit Test kiểm thử logic xử lý dữ liệu.',
             '', 'PENDING', '', '', v_now - 6 * v_hour);
    END IF;

    -- 4.5 Báo cáo vi phạm đa trạng thái & lịch sử xử lý (report_history)
    IF NOT EXISTS (SELECT 1 FROM public.reports) THEN
        INSERT INTO public.reports (author_id, target_id, reason, status, decision, category, evidence, action_taken, created_at) VALUES
            (v_anh, v_binh, 'Báo cáo mẫu: Hẹn lịch học nhưng chưa phản hồi đúng giờ.', 'NEW', '', 'Lịch học',
             'Lịch học hẹn lúc 19:00 ngày hôm qua tại thư viện nhưng chưa có phản hồi xác nhận.', 'NONE', v_now - 3 * v_hour);

        INSERT INTO public.reports (author_id, target_id, reason, status, decision, category, evidence, action_taken, created_at)
        VALUES (
            v_chi, v_binh, 'Gửi tin nhắn quảng cáo liên kết ngoài nội dung học tập nhiều lần.', 'IN_REVIEW',
            v_mod_name || ': Đã tiếp nhận kiểm tra lịch sử trò chuyện.', 'Spam / Quảng cáo',
            'Trích đoạn tin nhắn: ''Tham gia nhóm kiếm tiền nhanh...'' gửi lúc 20:15.', 'NONE', v_now - 5 * v_hour
        ) RETURNING id INTO v_r2;

        INSERT INTO public.reports (author_id, target_id, reason, status, decision, category, evidence, action_taken, created_at)
        VALUES (
            v_anh, v_chi, 'Phản ánh buổi học hoàn thành nhưng chưa thấy cập nhật chuỗi ngày học.', 'NEED_INFO',
            v_mod_name || ': Đề nghị người gửi bổ sung giờ kết thúc buổi học để đối chiếu.', 'Buổi học & Huy hiệu',
            'Người dùng báo đã học xong môn Kotlin nhưng mục Streak chưa cộng ngày.', 'NONE', v_now - 10 * v_hour
        ) RETURNING id INTO v_r3;

        INSERT INTO public.reports (author_id, target_id, reason, status, decision, category, evidence, action_taken, created_at)
        VALUES (
            v_binh, v_chi, 'Nghi ngờ chia sẻ tài liệu sai bản quyền và có dấu hiệu tái phạm nhiều lần.', 'ADMIN_NEED_INFO',
            v_admin_name || ': Đề nghị Kiểm duyệt viên bổ sung thêm lịch sử vi phạm trước khi khóa tài khoản.', 'Vi phạm nghiêm trọng',
            'Ảnh chụp đường dẫn chia sẻ tài liệu không rõ nguồn trong phòng chat nhóm.', 'NONE', v_now - 1 * v_day
        ) RETURNING id INTO v_r4;

        INSERT INTO public.reports (author_id, target_id, reason, status, decision, category, evidence, action_taken, created_at)
        VALUES (
            v_chi, v_anh, 'Ngôn từ trao đổi trong buổi học chưa lịch sự với bạn học mới.', 'RESOLVED',
            v_mod_name || ': Đã gửi cảnh báo nhắc nhở tuân thủ quy tắc cộng đồng.', 'Ứng xử',
            'Bản ghi nhận xét và tin nhắn trao đổi ngày 10/12.', 'WARNING', v_now - 2 * v_day
        ) RETURNING id INTO v_r5;

        INSERT INTO public.reports (author_id, target_id, reason, status, decision, category, evidence, action_taken, created_at)
        VALUES (
            v_binh, v_anh, 'Báo cáo nhầm tài khoản khi đặt trùng lịch học.', 'DISMISSED',
            v_mod_name || ': Đã xác minh hai bên tự điều chỉnh lịch thành công, bác bỏ báo cáo.', 'Lịch học',
            'Người báo cáo đã xác nhận gửi nhầm.', 'NONE', v_now - 3 * v_day
        ) RETURNING id INTO v_r6;

        INSERT INTO public.reports (author_id, target_id, reason, status, decision, category, evidence, action_taken, created_at)
        VALUES (
            v_chi, v_binh, 'Đăng nội dung mô tả hồ sơ có chứa số điện thoại quảng cáo dịch vụ làm hộ bài tập.', 'NEW',
            '', 'Nội dung không phù hợp', 'Mục giới thiệu hồ sơ chứa nội dung quảng cáo không đúng mục đích học tập.', 'NONE', v_now - 2 * v_hour
        ) RETURNING id INTO v_r_new;

        INSERT INTO public.reports (author_id, target_id, reason, status, decision, category, evidence, action_taken, created_at)
        VALUES (
            v_hanh, v_dung, 'Sử dụng lời lẽ xúc phạm bạn học trong đoạn trao đổi sau buổi học nhóm.', 'NEW',
            '', 'Ứng xử', 'Đoạn tin nhắn lúc 21:10 có nhiều từ ngữ công kích cá nhân khi góp ý bài tập.', 'NONE', v_now - 50 * 60000
        ) RETURNING id INTO v_r_extra_new;

        INSERT INTO public.reports (author_id, target_id, reason, status, decision, category, evidence, action_taken, created_at) VALUES
            (v_anh, v_dung, 'Hủy lịch học sát giờ liên tục 3 lần mà không thông báo trước.', 'NEW',
             '', 'Lịch học', 'Các buổi ngày 08/12, 10/12 và 12/12 đều bị hủy trước giờ học chưa đầy 10 phút.', 'NONE', v_now - 90 * 60000);

        INSERT INTO public.reports (author_id, target_id, reason, status, decision, category, evidence, action_taken, created_at)
        VALUES (
            v_chi, v_dung, 'Sao chép nội dung mô tả hồ sơ và ảnh đại diện của học viên khác.', 'IN_REVIEW',
            v_mod_name || ': Đã tiếp nhận và đang đối chiếu thời điểm cập nhật hồ sơ.', 'Giả mạo',
            'Hồ sơ của Đỗ Hoàng Dũng trùng hoàn toàn tiểu sử với tài khoản Phạm Minh Chi.', 'NONE', v_now - 4 * v_hour
        ) RETURNING id INTO v_r_in_rev2;

        INSERT INTO public.reports (author_id, target_id, reason, status, decision, category, evidence, action_taken, created_at)
        VALUES (
            v_dung, v_hanh, 'Báo cáo bị làm phiền ngoài giờ học nhưng chưa nêu rõ nội dung tin nhắn.', 'NEED_INFO',
            v_mod_name || ': Đề nghị người báo cáo cung cấp thời gian và nội dung tin nhắn cụ thể.', 'Quấy rối',
            'Chưa có trích đoạn tin nhắn hay thời điểm phát sinh cụ thể.', 'NONE', v_now - 11 * v_hour
        ) RETURNING id INTO v_r_need2;

        INSERT INTO public.reports (author_id, target_id, reason, status, decision, category, evidence, action_taken, created_at)
        VALUES (
            v_hanh, v_binh, 'Tài khoản tiếp tục gửi liên kết nghi lừa đảo sau khi đã từng bị nhắc nhở.', 'ESCALATED',
            v_mod_name || ': Chuyển Quản trị viên xem xét khóa tài khoản vì tái phạm.', 'Vi phạm nghiêm trọng',
            'Liên kết lạ gửi trong phòng chat lúc 18:40 yêu cầu đăng nhập tài khoản ngân hàng.', 'NONE', v_now - 14 * v_hour
        ) RETURNING id INTO v_r_esc1;

        INSERT INTO public.reports (author_id, target_id, reason, status, decision, category, evidence, action_taken, created_at)
        VALUES (
            v_anh, v_hanh, 'Nghi ngờ tạo nhiều buổi học ngắn bất thường để tăng nhanh số buổi và điểm đánh giá.', 'ADMIN_NEED_INFO',
            v_admin_name || ': Nhờ Kiểm duyệt viên đối chiếu thêm lịch sử buổi học rồi chuyển lại.', 'Gian lận đánh giá',
            'Có 4 buổi học liên tiếp được đánh giá 5 sao trong vòng 1 ngày.', 'NONE', v_now - 20 * v_hour
        ) RETURNING id INTO v_r_extra_adm;

        -- Lịch sử xử lý báo cáo (report_history)
        INSERT INTO public.report_history (report_id, actor_id, actor_name, actor_role, status, action_taken, note, created_at) VALUES
            (v_r2,          v_mod,   v_mod_name,   'MODERATOR', 'IN_REVIEW',       'NONE',    'Đã tiếp nhận kiểm tra lịch sử trò chuyện.', v_now - 4 * v_hour),
            (v_r3,          v_mod,   v_mod_name,   'MODERATOR', 'NEED_INFO',       'NONE',    'Đề nghị người gửi bổ sung giờ kết thúc buổi học để đối chiếu.', v_now - 8 * v_hour),
            (v_r4,          v_mod,   v_mod_name,   'MODERATOR', 'ESCALATED',       'NONE',    'Chuyển Quản trị viên xem xét hình thức khóa tài khoản do dấu hiệu tái phạm.', v_now - 18 * v_hour),
            (v_r4,          v_admin, v_admin_name, 'ADMIN',     'ADMIN_NEED_INFO', 'NONE',    'Đề nghị Kiểm duyệt viên bổ sung thêm lịch sử vi phạm trước khi khóa tài khoản.', v_now - 6 * v_hour),
            (v_r5,          v_mod,   v_mod_name,   'MODERATOR', 'RESOLVED',        'WARNING', 'Đã gửi cảnh báo nhắc nhở tuân thủ quy tắc cộng đồng.', v_now - 36 * v_hour),
            (v_r6,          v_mod,   v_mod_name,   'MODERATOR', 'DISMISSED',       'NONE',    'Đã xác minh hai bên tự điều chỉnh lịch thành công, bác bỏ báo cáo.', v_now - 60 * v_hour),
            (v_r_in_rev2,   v_mod,   v_mod_name,   'MODERATOR', 'IN_REVIEW',       'NONE',    'Đã tiếp nhận và đang đối chiếu thời điểm cập nhật hồ sơ.', v_now - 3 * v_hour),
            (v_r_need2,     v_mod,   v_mod_name,   'MODERATOR', 'NEED_INFO',       'NONE',    'Đề nghị người báo cáo cung cấp thời gian và nội dung tin nhắn cụ thể.', v_now - 9 * v_hour),
            (v_r_esc1,      v_mod,   v_mod_name,   'MODERATOR', 'ESCALATED',       'NONE',    'Chuyển Quản trị viên xem xét khóa tài khoản vì tái phạm.', v_now - 12 * v_hour),
            (v_r_extra_adm, v_mod,   v_mod_name,   'MODERATOR', 'ESCALATED',       'NONE',    'Chuyển Quản trị viên đánh giá dấu hiệu gian lận đánh giá.', v_now - 16 * v_hour),
            (v_r_extra_adm, v_admin, v_admin_name, 'ADMIN',     'ADMIN_NEED_INFO', 'NONE',    'Nhờ Kiểm duyệt viên đối chiếu thêm lịch sử buổi học rồi chuyển lại.', v_now - 5 * v_hour);

        -- 4.6 Thông báo kiểm duyệt mẫu
        IF NOT EXISTS (SELECT 1 FROM public.moderation_notifications) THEN
            INSERT INTO public.moderation_notifications (title, message, target_type, target_id, is_read, created_at) VALUES
                ('Quản trị viên yêu cầu bổ sung hồ sơ',
                 'Hồ sơ chuyển cấp cần bổ sung thêm lịch sử vi phạm trước khi Admin ra quyết định.',
                 'REPORT', v_r4, FALSE, v_now - 6 * v_hour),
                ('Báo cáo mới cần tiếp nhận',
                 'Phạm Minh Chi vừa gửi báo cáo về nội dung hồ sơ không phù hợp.',
                 'REPORT', v_r_new, FALSE, v_now - 2 * v_hour),
                ('Minh chứng kỹ năng chờ duyệt',
                 'Huỳnh Ngọc Anh đã gửi minh chứng kỹ năng Room Database đang chờ xác minh.',
                 'SKILL_PROOF', COALESCE(v_proof_pending, 0), FALSE, v_now - 3 * v_hour),
                ('Phản ánh ghi nhận buổi học / huy hiệu',
                 'Có phản ánh kiểm tra chuỗi ngày học của học viên — chạm để mở công cụ tra cứu.',
                 'PROGRESS', v_anh, TRUE, v_now - 9 * v_hour),
                ('Báo cáo mới về ứng xử cần xử lý',
                 'Võ Mỹ Hạnh vừa báo cáo lời lẽ xúc phạm trong trao đổi nhóm.',
                 'REPORT', v_r_extra_new, FALSE, v_now - 45 * 60000),
                ('Admin yêu cầu đối chiếu gian lận đánh giá',
                 'Hồ sơ nghi ngờ gian lận đánh giá vừa được Quản trị viên trả về để bổ sung.',
                 'REPORT', v_r_extra_adm, FALSE, v_now - 5 * v_hour),
                ('Minh chứng kỹ năng mới chờ duyệt',
                 'Đỗ Hoàng Dũng, Võ Mỹ Hạnh và Phạm Minh Chi vừa nộp hồ sơ minh chứng mới.',
                 'SKILL_PROOF', COALESCE(v_proof_extra, 0), FALSE, v_now - 75 * 60000);
        END IF;
    END IF;

    -- 4.7 Nhật ký quản trị mẫu
    IF NOT EXISTS (SELECT 1 FROM public.audit_logs) THEN
        INSERT INTO public.audit_logs (actor_id, actor_name, action, target_label, reason, created_at)
        VALUES (
            v_admin, v_admin_name, 'Khóa tài khoản', 'Lâm Anh Tuấn (tuan@costudy.local)',
            'Gửi tin nhắn quảng cáo ngoài nội dung học tập nhiều lần', v_now - 2 * v_day
        );
    END IF;
END $$;

COMMIT;
