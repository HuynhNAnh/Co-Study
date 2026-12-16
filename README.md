# Co-Study — Ứng dụng Ghép cặp Học tập (Android Kotlin + XML Views)

Ứng dụng Android học phần **Lập trình thiết bị di động**, giúp sinh viên tìm bạn học phù hợp, trao đổi kỹ năng, lên lịch học cùng nhau và duy trì chuỗi ngày học tập. Dự án được xây dựng theo kiến trúc **MVVM + Room Offline-First + Retrofit 2 + Supabase (PostgreSQL Cloud, Storage & Realtime)** giúp cả **3 thiết bị** (Học viên, Kiểm duyệt viên, Quản trị viên) dùng chung **1 cơ sở dữ liệu thời gian thực** trên mọi mạng Wi-Fi/4G, đồng thời vẫn đọc mượt dữ liệu cache khi mất mạng (và hỗ trợ fallback chạy cục bộ thuần Room khi chưa cấu hình khóa Supabase).

---

## 1. Hướng dẫn cài đặt và chạy ứng dụng

### Yêu cầu môi trường
- **Android Studio** (phiên bản hỗ trợ AGP `9.3.3` / Gradle `9.5.0`, JDK `17` hoặc `21`).
- **Android SDK:** `compileSdk = 37`, `targetSdk = 37`, `minSdk = 24` (Android 7.0 trở lên).
- **Cấu hình dự án:** AGP `9.3.3`, Gradle `9.5.0`, Kotlin `2.3.20`, KSP `2.3.6`, Room `2.8.4` (`version = 4`).
- Thiết bị Android thật (bật *USB Debugging*) hoặc **Android Emulator** (API 24+).

### Các thành phần trong gói mã nguồn hệ thống
| Thành phần | Đường dẫn trong gói mã nguồn | Mô tả |
| :--- | :--- | :--- |
| **App Học viên & Xác thực** | `app/src/main/java/com/ute/co_study/ui/auth/`, `ui/learner/` | Đăng nhập/Đăng ký phân quyền và trọn bộ 5 tab Học viên (`LearnerActivity`). |
| **Phân hệ Kiểm duyệt viên** | `app/src/main/java/com/ute/co_study/ui/moderator/` | Trọn bộ 5 tab Kiểm duyệt báo cáo, duyệt minh chứng kỹ năng (`ModeratorActivity`). |
| **Phân hệ Quản trị (Admin)** | `app/src/main/java/com/ute/co_study/ui/admin/` | Tích hợp trực tiếp trong cùng ứng dụng Android (`AdminActivity` 5 tab: Tổng quan, Tài khoản, Kỹ năng, Báo cáo, Cấu hình & Nhật ký). |
| **Tầng dữ liệu & MVVM** | `app/src/main/java/com/ute/co_study/{data,model,repository,viewmodel}/` | Room Database `costudy_database.db` (12 bảng Offline Cache, Migration `1→2→3→4`), tầng `data/remote/` (Retrofit 2 + Supabase PostgREST + Storage + Realtime WebSocket), `CoStudyApplication`, Repository RBAC và ViewModel. |
| **Cơ sở dữ liệu SQL** | `sql/supabase_schema.sql`, `sql/supabase_seed.sql`, `sql/costudy_database.sql` | Kịch bản **PostgreSQL Supabase** 12 bảng (khóa ngoại, chỉ mục, Realtime, Storage bucket `costudy-media`) + dữ liệu mẫu khởi tạo 1 lần, kèm bản SQLite đối chiếu Room v4. |
| **Thiết kế tham chiếu** | `figma/` | 82 màn hình thiết kế tham chiếu chia 3 vai trò (`01_Nguoi_dung`, `02_Kiem_duyet_vien`, `03_Admin`). |

### Cách 1: Chạy trực tiếp trên Android Studio (Khuyên dùng)
1. Giải nén gói mã nguồn (thư mục `Co-Study/`).
2. Mở **Android Studio** → **File → Open...** → chọn thư mục `Co-Study/`.
3. Chờ **Gradle Sync** hoàn tất (Android Studio tự động tạo `local.properties` theo đường dẫn Android SDK trên máy).
4. Chọn module `app`, chọn thiết bị/máy ảo (API 24+) và nhấn **Run (Shift + F10)**.
5. Ứng dụng **tự động khởi tạo Room Database (`costudy_database.db`) và nạp dữ liệu mẫu khi mở lần đầu** — **không cần cài đặt máy chủ CSDL hay import SQL thủ công**.

### Cách 2: Biên dịch và cài đặt bằng dòng lệnh Gradle (Windows PowerShell)
```powershell
# Biên dịch tệp cài đặt APK Debug (app/build/outputs/apk/debug/app-debug.apk)
.\gradlew.bat :app:assembleDebug

# Cài đặt trực tiếp lên máy ảo hoặc thiết bị đang kết nối adb
.\gradlew.bat :app:installDebug
```

### Cấu hình CSDL dùng chung trên Supabase cho 3 máy (Miễn phí)
1. Tạo 1 Project miễn phí trên [Supabase](https://supabase.com) (khuyên chọn Region `ap-southeast-1` Singapore).
2. Mở **SQL Editor → New query** và chạy lần lượt 2 tệp:
   - `sql/supabase_schema.sql` (tạo 12 bảng PostgreSQL, khóa ngoại, chỉ mục, bật Supabase Realtime và tạo bucket ảnh `costudy-media`).
   - `sql/supabase_seed.sql` (nạp idempotent 30 tài khoản mẫu, 15 kỹ năng, buổi học chuỗi 4 ngày, tin nhắn, báo cáo và minh chứng kỹ năng).
3. Vào **Project Settings → API** lấy `Project URL` và `Publishable / anon key`, sau đó thêm 2 dòng vào tệp `local.properties` (hoặc tạo `supabase.properties` theo mẫu `supabase.properties.example` — cả 2 tệp đều nằm trong `.gitignore`):
   ```properties
   SUPABASE_URL=https://<project-ref>.supabase.co
   SUPABASE_ANON_KEY=<publishable_hoac_anon_key>
   ```
4. Biên dịch 1 tệp `app-debug.apk` duy nhất rồi cài lên cả **3 thiết bị** (Máy 1 đăng nhập `anh@costudy.local`, Máy 2 đăng nhập `mod@costudy.local`, Máy 3 đăng nhập `admin@costudy.local`). Khi màn Đăng nhập hiện nhãn **`● CSDL dùng chung Supabase · Trực tuyến (Realtime)`**, cả 3 máy đã đồng bộ chung dữ liệu và hình ảnh theo thời gian thực.

> **Lưu ý bảo mật cho bản đồ án:** Tệp `sql/supabase_schema.sql` thiết lập policy mở cho `anon` trên 12 bảng học tập và bucket `costudy-media` để giữ nguyên 30 tài khoản mẫu `@costudy.local` cùng kiểm soát quyền RBAC tại `CoStudyRepository`. Khi triển khai thực tế cần kết hợp **Supabase Auth JWT**, chính sách **RLS chi tiết theo `auth.uid()` / `app_metadata.role`** và băm mật khẩu (`bcrypt`/`Argon2`).

### Đối chiếu cơ sở dữ liệu cục bộ (`sql/costudy_database.sql`)
- Nếu cần kiểm tra độc lập cấu trúc 12 bảng và dữ liệu mẫu, có thể mở và chạy trực tiếp tệp `sql/costudy_database.sql` trên **DB Browser for SQLite**, **DBeaver**, **DataGrip** hoặc lệnh `sqlite3 costudy_demo.db < sql/costudy_database.sql`.

### Kho dữ liệu mẫu (lưu bền vững trong Room `costudy_database.db`)

Ứng dụng tự động nạp idempotent **30 tài khoản mẫu** (26 Học viên gồm 25 đang hoạt động và 1 tài khoản đang khóa `tuan@costudy.local`, 2 Kiểm duyệt viên, 2 Quản trị viên), **15 kỹ năng mẫu**, cùng kết nối, tin nhắn, lịch học (có sẵn chuỗi 4 ngày liên tiếp cho `anh@costudy.local`), đánh giá, báo cáo và minh chứng kỹ năng.

Tất cả tài khoản mẫu dùng chung mật khẩu **`123456`** (4 tài khoản chính có sẵn `RadioGroup` chọn nhanh trên màn hình Đăng nhập):

| Email | Mật khẩu | Vai trò (`role`) | Giao diện đích |
| :--- | :--- | :--- | :--- |
| `anh@costudy.local` | `123456` | `LEARNER` (Học viên) | `LearnerActivity` |
| `binh@costudy.local` | `123456` | `LEARNER` (Học viên) | `LearnerActivity` |
| `mod@costudy.local` | `123456` | `MODERATOR` (Kiểm duyệt viên) | `ModeratorActivity` |
| `admin@costudy.local` | `123456` | `ADMIN` (Quản trị viên) | `AdminActivity` |

> Ngoài 4 tài khoản trên còn có 26 tài khoản `@costudy.local` khác (`chi`, `dung`, `hanh`, `khoa`, `linh`, `minh`, `ngoc`, `phuc`, `quynh`, `son`, `thao`, `trung`, `uyen`, `vy`, `dat`, `giang`, `hieu`, `khanh`, `lan`, `nam`, `oanh`, `phong`, `trang`, `tuan` [đang khóa], `mod2` [Lê Thảo Nguyên], `admin2` [Đặng Thái Nguyên]) đều dùng mật khẩu `123456`. Trong 4 tài khoản chính: `anh` (Huỳnh Ngọc Anh), `binh` (Trần Phước Bình), `mod` (Bùi Tá Lanh), `admin` (Phạm Quản Trị Viên). Đây là dữ liệu cục bộ phục vụ học tập trên thiết bị.

---

## 2. Đăng nhập phân quyền & 3 giao diện 5 tab theo vai trò

- **Đăng nhập phân quyền (`LoginActivity`) & Đăng ký (`RegisterActivity`)**:
  - Xác thực email, mật khẩu và trạng thái khóa tài khoản trong Room Database (`costudy_database.db`, `version = 4` với 12 bảng và Migration `1→2→3→4`).
  - Biểu mẫu `TextInputLayout` (Material 3) có nhãn nổi, nút ẩn/hiện mật khẩu và báo lỗi trực tiếp trên từng trường.
  - Điều hướng bằng **Explicit Intent** vào đúng giao diện theo `role`:
    - `LEARNER` → `LearnerActivity` (xanh ngọc `#0F766E`)
    - `MODERATOR` → `ModeratorActivity` (hổ phách `#B45309`)
    - `ADMIN` → `AdminActivity` (xanh ngọc / xanh dương quản trị)
  - Đăng ký tài khoản Học viên mới dùng **Activity Result API (`StartActivityForResult`)**, tự điền lại email sau khi tạo thành công.

- **Giao diện Học viên — `LearnerActivity` (5 tab: Trang chủ · Ghép cặp · Tin nhắn · Lịch học · Cá nhân)**:
  - **Trang chủ (`LearnerHomeFragment`)**: hàng lời chào gọn kèm nút *Tìm bạn học* nhanh; **thẻ Chuỗi học tập 7 ngày nổi bật** có 5 cấp tiến hóa ngọn lửa theo nhiệt độ (*Đốm lửa nhỏ → Lửa vàng ấm → Lửa đỏ rực → Lửa xanh siêu nhiệt → Lửa tím cực đại*); gợi ý bạn học phù hợp nhất và buổi học sắp tới gần nhất.
  - **Ghép cặp (`PartnerListFragment`, `PartnerDetailFragment`)**: thanh tìm kiếm và dải chip lọc (*Tất cả*, *Lời mời & Kết nối*, danh mục 15 kỹ năng) tự cuộn ẩn (`CoordinatorLayout` + `AppBarLayout`) để ưu tiên danh sách bạn học; thẻ bạn học hiển thị ảnh đại diện tròn, kỹ năng *Chia sẻ* / *Muốn học*, `% phù hợp`, điểm đánh giá trung bình; gửi/chấp nhận/từ chối lời mời, gửi email qua **Implicit Intent (`ACTION_SENDTO`)**, báo cáo vi phạm.
  - **Tin nhắn (`ChatListFragment`, `ChatFragment`)**: danh sách cuộc trò chuyện có thanh tìm kiếm tự cuộn ẩn; màn hình trò chuyện bong bóng trái/phải tối ưu toàn chiều cao, tự ẩn thanh tab đáy khi mở hội thoại.
  - **Lịch học (`SessionListFragment`)**: điều hướng tháng gọn 1 dòng có nút **Thu gọn / Lịch tuần**; dải 7 ngày (`T2–CN`) căn giữa đều có chấm đánh dấu và tự cuộn ẩn khi lướt danh sách; bộ chuyển *Sắp tới / Đã hoàn thành*; thẻ buổi học dạng Timeline; đề xuất lịch (`DatePickerDialog` + `TimePickerDialog`), xác nhận, hủy, hoàn thành sau giờ kết thúc và đánh giá 1–5 sao bằng `RatingBar`.
  - **Cá nhân (`LearnerProfileFragment`, `EditProfileBottomSheetFragment`, `SubmitSkillProofBottomSheetFragment`)**:
    - Nền Hero pastel bo cong kèm 2 nút tròn nổi (chỉnh sửa hồ sơ, đăng xuất), avatar trung tâm chạm đổi ảnh ngay bằng `ActivityResultContracts.GetContent()` và tự lưu vào **Internal Storage** (`filesDir`).
    - Thẻ nổi **Cấp độ (`Lv. X`) & thanh tiến trình `%`** tính từ số buổi học, chuỗi, thời lượng và huy hiệu.
    - **Thẻ Chuỗi học tập nổi bật** tiến hóa màu nền & ngọn lửa theo 5 cấp nhiệt độ.
    - Thẻ vòng tròn **Hoàn thiện hồ sơ (`%`) & Kỹ năng trao đổi** (hiển thị cả chip kỹ năng chia sẻ đã duyệt, chip *Chờ duyệt* và kỹ năng muốn học) kèm **BottomSheet chỉnh sửa hồ sơ**: kỹ năng muốn học chọn qua **ComboBox (`ExposedDropdownMenu`) bỏ dấu tiếng Việt**; kỹ năng chia sẻ mới bắt buộc gửi minh chứng chờ duyệt.
    - Thẻ **Minh chứng kỹ năng chia sẻ** hiển thị trạng thái **Chờ duyệt / Đã duyệt / Đã từ chối** (kèm phản hồi của Kiểm duyệt viên & nút gửi lại nếu bị từ chối) và **BottomSheet gửi minh chứng** hỗ trợ chọn ảnh minh chứng từ thiết bị lưu bền vững vào `filesDir`.
    - Lưới thống kê Bento 1 + 2 (*Số buổi hoàn thành*, *Chuỗi hiện tại*, *Tổng thời gian học*) và khu vực **Thành tích & Huy hiệu** dạng lưới 2 cột có ngọn lửa lớn dần & đổi màu theo mốc (`Chuỗi 3 ngày` đỏ rực, `Chuỗi 7 ngày` xanh siêu nhiệt, `Chuỗi 30 ngày` tím cực đại, `5 buổi cùng bạn`).

- **Giao diện Kiểm duyệt viên — `ModeratorActivity` (5 tab: Tổng quan · Báo cáo · Minh chứng · Thông báo · Hồ sơ)**:
  - **Tổng quan (`ModeratorHomeFragment`)**: bảng điều khiển KPI nhanh, danh sách báo cáo ưu tiên và công cụ kiểm duyệt.
  - **Báo cáo (`ModerationListFragment`, `ReportDetailFragment`)**: 3 thẻ KPI + tìm kiếm + lọc trạng thái tự cuộn ẩn, phân trang, xem bằng chứng, ghi nhận lịch sử xử lý đa bước (`ReportHistory`), yêu cầu User bổ sung, cảnh báo/ẩn nội dung, bác bỏ hoặc chuyển cấp/bổ sung lại cho Quản trị viên.
  - **Minh chứng (`ModeratorSkillProofListFragment`, `SkillProofDetailFragment`)**: hàng đợi kiểm duyệt minh chứng kỹ năng có phân trang, hỗ trợ xem & phóng to ảnh minh chứng do học viên đính kèm; khi duyệt sẽ tự động cập nhật kỹ năng chia sẻ cho học viên.
  - **Tra cứu buổi học & huy hiệu (`ModeratorProgressLookupFragment`)**: đối chiếu buổi học, quy tắc gộp trùng ngày và chuỗi ngày học theo UTC+7.
  - **Thông báo (`ModeratorNotificationsFragment`) & Hồ sơ (`ModeratorProfileFragment`)**: lọc thông báo chưa đọc, đánh dấu đã đọc tất cả, cài đặt xác nhận thao tác kiểm duyệt.

- **Giao diện Quản trị viên — `AdminActivity` (5 tab: Tổng quan · Tài khoản · Kỹ năng · Báo cáo · Cá nhân)**:
  - **Tổng quan (`AdminHomeFragment`)**: tóm tắt tình hình hệ thống, báo cáo chuyển cấp cần chú ý, thành viên và nhật ký gần đây.
  - **Tài khoản (`AdminAccountsFragment`, `AdminAccountDetailFragment`)**: 3 thẻ KPI + tìm kiếm + lọc vai trò/trạng thái tự cuộn ẩn; xem chi tiết, khóa/mở khóa tài khoản kèm lý do khóa (chặn tự khóa và chặn khóa/hạ quyền tài khoản `ADMIN`) và phân quyền *Học viên ↔ Kiểm duyệt viên*.
  - **Kỹ năng (`AdminSkillsFragment`, `SkillDialogFragment`)**: tìm kiếm tự cuộn ẩn, thêm/sửa/xóa danh mục kỹ năng hệ thống.
  - **Báo cáo (`ModerationListFragment`, `ReportDetailFragment`)**: xử lý báo cáo chuyển cấp, yêu cầu Kiểm duyệt viên bổ sung (`ADMIN_NEED_INFO` kèm thông báo và lịch sử xử lý) hoặc xử lý & khóa tài khoản vi phạm (tự động ghi đầy đủ cả `ReportHistory` và `AuditLog`).
  - **Cá nhân, Cấu hình & Nhật ký (`AdminProfileFragment`, `AdminConfigFragment`, `AdminJournalFragment`)**: thiết lập quy tắc hệ thống (`SystemConfig`: hạn mức lời mời, thời lượng tối thiểu áp dụng trực tiếp khi đề xuất lịch học, mốc streak/huy hiệu áp dụng trực tiếp khi tính tiến độ, hạn xử lý báo cáo) và tra cứu nhật ký thao tác quản trị (`AuditLog`).

> **Tối ưu hiển thị chung:** Thanh tiêu đề (`52dp`) và các khối tìm kiếm/lọc/KPI trên toàn bộ màn hình danh sách đều được thu gọn và hỗ trợ tự cuộn ẩn (`CoordinatorLayout` + `AppBarLayout`) để ưu tiên không gian cho nội dung chính.

---

## 3. Ánh xạ nội dung bài học đã áp dụng

| Bài giảng | Nội dung đã áp dụng trong dự án |
| :--- | :--- |
| **Bài 2 — Kotlin (XML Views)** | `data class` + `copy()`, Null Safety (`?.`, `?:`), `lateinit var`, `by lazy`, Scope Functions (`apply`, `let`, `with`, `run`), Extension Functions & Higher-Order Function (`toast`, `show`, `gone`, `visibleIf`, `trimmedText`, `showConfirmDialog`, `bindAvatar` trong `utils/ViewExtensions.kt`), ViewBinding (`viewBinding = true`). |
| **Bài 3 — Activity & Intent** | Khai báo Activity trong `AndroidManifest.xml` (`exported` và `<queries>` Package Visibility cho `mailto:` trên Android 11+), `onSaveInstanceState` giữ trạng thái khi xoay màn hình, **Explicit Intent** phân quyền + `FLAG_ACTIVITY_NEW_TASK \| FLAG_ACTIVITY_CLEAR_TASK` khi đăng xuất, **Implicit Intent** gửi email (kiểm tra `resolveActivity`), **Activity Result API** (`StartActivityForResult` cho Đăng ký & `GetContent` chọn ảnh). |
| **Bài 4 — Views & Layouts** | `ConstraintLayout`, `CoordinatorLayout` + `AppBarLayout`, `LinearLayout` chia tỉ lệ `layout_weight`, Widgets Material 3 (`TextInputLayout`, `MaterialAutoCompleteTextView` / `ExposedDropdownMenu`, `BottomSheetDialogFragment`, `LinearProgressIndicator`, `CircularProgressIndicator`, `MaterialButton`, `ShapeableImageView`, `MaterialCardView`, `ChipGroup`, `RadioGroup`, `SwitchMaterial`, `RatingBar`), VectorDrawable đa lớp, quản lý tài nguyên tại `strings.xml`, `colors.xml`, `dimens.xml`, `styles.xml`. |
| **Bài 5 — Tương tác người dùng** | Tìm kiếm thời gian thực (`doAfterTextChanged`), bộ lọc gợi ý bỏ dấu tiếng Việt cho ComboBox, lọc bằng `ChipGroup`, kiểm tra dữ liệu đầu vào trước khi đóng Dialog/BottomSheet, `Toast`, `AlertDialog`, `DatePickerDialog`, `TimePickerDialog`. |
| **Bài 7 — Fragment & MVVM** | `FragmentContainerView`, kiểm tra `if (savedInstanceState == null)`, `setReorderingAllowed(true)`, `addToBackStack(null)`, Backing Property `_binding = null` trong `onDestroyView()`, **Fragment Result API** (`setFragmentResult` / `setFragmentResultListener`), không tạo constructor có tham số cho Fragment, chia sẻ ViewModel qua `activityViewModels()`. |
| **Bài 8 — RecyclerView & ListAdapter** | `RecyclerView` + `ViewHolder` (ViewBinding) + `LinearLayoutManager`, `ListAdapter` + `DiffUtil.ItemCallback` + `submitList()`, Lambda Callback, trạng thái tải/lỗi/rỗng, `FloatingActionButton`, tách hoàn toàn `RecyclerView` khỏi `ScrollView` dọc. |
| **Bài 9 — Room Database, REST API (Retrofit 2) & MVVM** | 3 trụ cột Room (`@Entity` 12 bảng có `ForeignKey` & `Index`, `@Dao` với `@Upsert`/`suspend fun`/`Flow`, `@Database` Singleton + `MIGRATION_1_2`, `MIGRATION_2_3` & `MIGRATION_3_4`), **Retrofit 2 + OkHttp + Gson** gọi Supabase PostgREST & Storage API, **Supabase Realtime WebSocket** đồng bộ < 1 giây giữa 3 máy, **Coil** tải & cache ảnh đại diện/minh chứng, luồng một chiều UDF (`View → ViewModel → Repository → Room/Supabase`), `CoStudyApplication`, `asLiveData(Dispatchers.IO)` và `viewModelScope.launch(Dispatchers.IO)`. |

> **Chế độ dự phòng Offline-First:** Nếu chưa cấu hình `SUPABASE_URL`/`SUPABASE_ANON_KEY` trong `local.properties`, ứng dụng tự động vận hành ở chế độ Room cục bộ thuần túy; khi đã cấu hình Supabase, Room đóng vai trò **Offline Cache (Single Source of Truth)** giúp xem mượt dữ liệu khi mất mạng và tự đồng bộ lại ngay khi có Internet.

---

## 4. Cấu trúc mã nguồn chính (`app/src/main/java/com/ute/co_study/`)

- `model/`
  - `Role.kt`: hằng số vai trò (`LEARNER`, `MODERATOR`, `ADMIN`) và trạng thái nghiệp vụ.
  - `Entities.kt`: 12 bảng Room (`Account`, `Skill`, `Connection`, `StudySession`, `ChatMessage`, `Report`, `ReportHistory`, `SkillProof`, `ModerationNotification`, `Review`, `SystemConfig`, `AuditLog`).
  - `LearningProgress.kt`: tính chuỗi ngày học tập (UTC+7), trạng thái 7 ngày trong tuần (`T2–CN`), huy hiệu, cấp độ (`LearnerLevelInfo`), `%` hoàn thiện hồ sơ và tổng thời lượng học.
- `data/`
  - `CoStudyDao.kt`: các truy vấn CRUD (`@Insert`, `@Update`, `@Delete`, `@Query`) và `Flow`.
  - `CoStudyDatabase.kt`: Room Database Singleton (`costudy_database.db`, `version = 4`, kèm `MIGRATION_1_2`, `MIGRATION_2_3` và `MIGRATION_3_4`).
- `repository/`
  - `CoStudyRepository.kt`: xử lý toàn bộ nghiệp vụ, kiểm tra quyền theo vai trò, nạp kho dữ liệu mẫu 30 tài khoản (`ensureSampleCatalogData`) và dữ liệu kiểm duyệt (`ensureModeratorDemoData`).
- `viewmodel/`
  - `CoStudyViewModel.kt`, `CoStudyViewModelFactory.kt`: quản lý `LiveData` và Coroutines trên `Dispatchers.IO`.
- `utils/`
  - `ViewExtensions.kt`: extension functions Kotlin, định dạng ngày/giờ/nhãn, hiển thị avatar tròn, tính `% phù hợp` kỹ năng và lưu ảnh vào `filesDir`.
- `ui/`
  - `auth/`: `LoginActivity`, `RegisterActivity`, `AuthIntentKeys`.
  - `learner/`: `LearnerActivity`, `LearnerHomeFragment`, `PartnerListFragment`, `PartnerDetailFragment`, `ChatListFragment`, `ChatFragment`, `SessionListFragment`, `LearnerProfileFragment`, `EditProfileBottomSheetFragment`, `SubmitSkillProofBottomSheetFragment`, `StreakUiHelper`, `LearnerDialogs`.
  - `moderator/`: `ModeratorActivity`, `ModeratorHomeFragment`, `ModerationListFragment`, `ReportDetailFragment`, `ModeratorSkillProofListFragment`, `SkillProofDetailFragment`, `ModeratorProgressLookupFragment`, `ModeratorNotificationsFragment`, `ModeratorProfileFragment`, `ModeratorSettings`, `ModeratorAdapters`, `ModeratorDialogs`.
  - `admin/`: `AdminActivity`, `AdminHomeFragment`, `AdminAccountsFragment`, `AdminAccountDetailFragment`, `AdminSkillsFragment`, `SkillDialogFragment`, `AdminConfigFragment`, `AdminJournalFragment`, `AdminProfileFragment`.
  - `adapter/`: `CourseAdapters.kt` (`PartnerListAdapter`, `ConversationListAdapter`, `CardListAdapter`, `AdminAccountAdapter`, `SessionListAdapter`, `ChatMessageAdapter`).

- Tệp `sql/costudy_database.sql` chứa kịch bản SQLite DDL 12 bảng (đồng bộ Room `version = 4`) và dữ liệu mẫu tham chiếu.
- Các ảnh thiết kế tham khảo trong thư mục `figma/` (82 màn hình chia 3 vai trò) được giữ nguyên để đối chiếu giao diện.

---

## 5. Kiểm thử

### Kiểm thử tự động

```powershell
# Biên dịch APK Debug và chạy 6 Unit Tests (LearningProgressTest, ModeratorLogicTest)
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest

# Chạy 11 kiểm thử Room trên máy ảo / thiết bị Android (RoomWorkflowTest, ModeratorRoomTest)
.\gradlew.bat :app:connectedDebugAndroidTest
```

### Kịch bản kiểm thử thủ công đề xuất

1. **Phân quyền đăng nhập & Kho 30 tài khoản**: thử đăng nhập lần lượt `anh@costudy.local` → `LearnerActivity`, `mod@costudy.local` → `ModeratorActivity`, `admin@costudy.local` → `AdminActivity`, và thử `tuan@costudy.local` để kiểm tra chặn đăng nhập tài khoản bị khóa.
2. **Luồng Học viên**: xem thẻ chuỗi lửa tiến hóa trên **Trang chủ** & **Cá nhân**; mở **Chỉnh sửa hồ sơ & kỹ năng** để gõ tìm kỹ năng trên ComboBox và thêm/gỡ chip; sang **Ghép cặp** gửi lời mời cho Bình (`binh@costudy.local`); đăng xuất sang Bình để chấp nhận, nhắn tin và đề xuất lịch học; kiểm tra thu gọn lịch ở tab **Lịch học**.
3. **Luồng Kiểm duyệt & Quản trị**: đăng nhập Kiểm duyệt viên → kiểm tra báo cáo, minh chứng kỹ năng, tra cứu buổi học & huy hiệu, chuyển cấp báo cáo lên Admin → đăng xuất sang Quản trị viên để xử lý/khóa tài khoản, quản lý 30 tài khoản, sửa kỹ năng, cập nhật cấu hình hệ thống và kiểm tra nhật ký quản trị.

---

## 6. Thành viên dự án

| Thành viên | Vai trò phụ trách | Đóng góp chính trong dự án |
| :--- | :--- | :--- |
| **Huỳnh Ngọc Anh** | Học viên (`LEARNER`) & Điều phối | Quản lý Trello, thiết kế toàn bộ luồng Học viên 5 tab (Trang chủ, Ghép cặp, Tin nhắn, Lịch học, Cá nhân với hệ thống cấp độ, 5 cấp tiến hóa ngọn lửa streak và ComboBox chọn kỹ năng), xây dựng kho dữ liệu mẫu 30 tài khoản, hợp nhất kiến trúc MVVM + Room và tối ưu giao diện toàn ứng dụng (`HNgAnh`). |
| **Bùi Tá Lanh** | Kiểm duyệt viên (`MODERATOR`) | Xây dựng hoàn chỉnh giao diện Kiểm duyệt viên 5 tab (Tổng quan, hàng đợi báo cáo phân trang kèm bằng chứng & lịch sử xử lý đa bước, duyệt minh chứng kỹ năng, tra cứu buổi học & huy hiệu, thông báo, cài đặt kiểm duyệt và bộ test `ModeratorLogicTest`/`ModeratorRoomTest` — nhánh `Lanh`). |
| **Đặng Thái Nguyên** | Quản trị viên (`ADMIN`) | Xây dựng hoàn chỉnh giao diện Quản trị viên 5 tab (Tổng quan, quản lý tài khoản kèm chi tiết/khóa theo lý do/phân quyền, danh mục kỹ năng, xử lý báo cáo chuyển cấp, cấu hình quy tắc hệ thống `SystemConfig` và nhật ký quản trị `AuditLog` — nhánh `ThaiNguyen`). |

---

## 7. Liên kết dự án

- [Mã nguồn Co-Study trên GitHub](https://github.com/HuynhNAnh/Co-Study)
- [Thiết kế và prototype Co-Study trên Figma](https://www.figma.com/design/iTZkd0nWiIRL7BymVElCja/Co-Study?m=auto&t=DIT3j7JqIclm1wUl-6)
- [Bảng phân công công việc trên Trello](https://trello.com/b/pCVt8mXD/126ltdd01co-study-%E1%BB%A9ng-d%E1%BB%A5ng-k%E1%BA%BFt-n%E1%BB%91i-va-ghep-c%E1%BA%B7p-h%E1%BB%8Dc-t%E1%BA%ADp-cho-sinh-vien)
- [Tài liệu tham khảo của dự án](https://docs.google.com/document/d/1Ab1jf46Tx87avLxAyYE_pUHTrtohG1Lg/edit?usp=sharing&ouid=105692628120061086882&rtpof=true&sd=true)
