# Co-Study — Ứng dụng Ghép cặp Học tập (Android Kotlin + XML Views)

Ứng dụng Android học phần **Lập trình thiết bị di động**, xây dựng theo mô hình **MVVM + Room Database** hoàn toàn **ngoại tuyến** (lưu trữ bền vững trên thiết bị, không cần backend, máy chủ hay kết nối Internet).

---

## 1. Hướng dẫn chạy ứng dụng

1. Mở thư mục dự án bằng **Android Studio**, chờ **Gradle Sync** hoàn tất.
2. Chọn module `app` và nhấn **Run** trên máy ảo hoặc thiết bị Android (API 24 / Android 7.0 trở lên).
3. Cấu hình hiện tại: AGP `9.3.3`, Gradle `9.5.0`, Kotlin `2.3.20`, `compileSdk`/`targetSdk` `37`, `minSdk` `24`.

### Tài khoản mẫu (tự tạo lần đầu trong Room)

Tất cả tài khoản mẫu dùng chung mật khẩu **`123456`** (có sẵn nút chọn nhanh bằng `RadioGroup` ngay trên màn hình Đăng nhập):

| Email | Mật khẩu | Vai trò (`role`) | Giao diện đích |
| :--- | :--- | :--- | :--- |
| `anh@costudy.local` | `123456` | `LEARNER` (Học viên) | `LearnerActivity` |
| `binh@costudy.local` | `123456` | `LEARNER` (Học viên) | `LearnerActivity` |
| `mod@costudy.local` | `123456` | `MODERATOR` (Kiểm duyệt viên) | `ModeratorActivity` |
| `admin@costudy.local` | `123456` | `ADMIN` (Quản trị viên) | `AdminActivity` |

> Đây là dữ liệu đăng nhập cục bộ phục vụ học tập trên thiết bị, không sử dụng mật khẩu thật.

---

## 2. Đăng nhập phân quyền & 3 giao diện theo vai trò

- **Trang Đăng nhập phân quyền (`LoginActivity`) & Đăng ký (`RegisterActivity`)**:
  - Xác thực email, mật khẩu và trạng thái khóa tài khoản trong Room Database (`costudy_database.db`).
  - Dựa vào trường `role` của tài khoản để điều hướng bằng **Explicit Intent** vào đúng giao diện:
    - `LEARNER` → `LearnerActivity` (chủ đề màu xanh ngọc)
    - `MODERATOR` → `ModeratorActivity` (chủ đề màu hổ phách)
    - `ADMIN` → `AdminActivity` (chủ đề màu xanh dương)
  - Đăng ký tài khoản Học viên mới dùng **Activity Result API (`StartActivityForResult`)**, tự điền lại email sau khi tạo thành công.

- **Giao diện Học viên — `LearnerActivity` (3 tab: Bạn học · Lịch học · Hồ sơ)**:
  - Tìm kiếm bạn học theo tên/kỹ năng, lọc theo *Tất cả bạn học* hoặc *Lời mời & Kết nối*.
  - Xem hồ sơ bạn học, gửi/chấp nhận/từ chối lời mời kết nối, gửi email qua **Implicit Intent (`ACTION_SENDTO`)**, gửi báo cáo vi phạm.
  - Nhắn tin trực tiếp với bạn học đã kết nối (lưu trong Room; đổi tài khoản trên cùng thiết bị để phản hồi).
  - Đề xuất lịch học (`DatePickerDialog` + `TimePickerDialog`), xác nhận, hủy, hoàn thành sau giờ kết thúc và đánh giá 1–5 sao (mỗi người 1 lần/buổi).
  - Cập nhật hồ sơ, chọn ảnh đại diện bằng `ActivityResultContracts.GetContent()` (lưu vào **Internal Storage** `filesDir`), theo dõi chuỗi ngày học tập & huy hiệu.

- **Giao diện Kiểm duyệt viên — `ModeratorActivity`**:
  - Xem thống kê hàng đợi báo cáo (*Mới tiếp nhận / Đang xử lý / Chuyển Quản trị*).
  - Tìm kiếm và lọc báo cáo (*Tất cả / Cần xử lý / Đã đóng*).
  - Xem chi tiết báo cáo, nhập ghi chú và cập nhật trạng thái (*Đang xử lý*, *Chuyển Quản trị*, *Đã xử lý*, *Bác bỏ*). Báo cáo đã chuyển cấp (`ESCALATED`) chỉ Quản trị viên mới có quyền xử lý tiếp.

- **Giao diện Quản trị viên — `AdminActivity` (3 tab: Tài khoản · Kỹ năng · Báo cáo)**:
  - **Tài khoản**: xem thống kê, tìm kiếm và khóa/mở khóa tài khoản bằng `SwitchMaterial` kèm hộp thoại xác nhận (không cho tự khóa chính mình).
  - **Kỹ năng**: thêm, sửa tên (`SkillDialogFragment` qua `FloatingActionButton`) và xóa danh mục kỹ năng.
  - **Báo cáo**: theo dõi và xử lý toàn bộ báo cáo, bao gồm báo cáo được Kiểm duyệt viên chuyển cấp.

---

## 3. Ánh xạ nội dung bài học đã áp dụng

| Bài giảng | Nội dung đã áp dụng trong dự án |
| :--- | :--- |
| **Bài 2 — Kotlin (XML Views)** | `data class` + `copy()`, Null Safety (`?.`, `?:`), `lateinit var`, `by lazy`, Scope Functions (`apply`, `let`, `with`, `run`), Extension Functions & Higher-Order Function (`toast`, `show`, `gone`, `visibleIf`, `trimmedText`, `showConfirmDialog` trong `utils/ViewExtensions.kt`), ViewBinding (`viewBinding = true`). |
| **Bài 3 — Activity & Intent** | Khai báo Activity trong `AndroidManifest.xml` (`exported`), `onSaveInstanceState` giữ trạng thái khi xoay màn hình, **Explicit Intent** phân quyền + `FLAG_ACTIVITY_NEW_TASK \| FLAG_ACTIVITY_CLEAR_TASK` khi đăng xuất, **Implicit Intent** gửi email (kiểm tra `resolveActivity`), **Activity Result API** (`StartActivityForResult` cho Đăng ký & `GetContent` chọn ảnh). |
| **Bài 4 — Views & Layouts** | `ConstraintLayout` làm bố cục chính phẳng, `LinearLayout` chia tỉ lệ `layout_weight` + `0dp`, đầy đủ Widgets (`TextView`, `EditText` + `.error`/`requestFocus()`, `MaterialButton` Filled/Outlined/Text, `ImageView` `centerCrop`, `MaterialCardView`, `RadioGroup`, `CheckBox`, `SwitchMaterial`), đơn vị chuẩn `dp`/`sp`, quản lý tài nguyên sạch tại `strings.xml`, `colors.xml`, `dimens.xml`, `styles.xml` (không hardcode chuỗi và mã màu trong XML). |
| **Bài 5 — Tương tác người dùng** | Tìm kiếm thời gian thực (`doAfterTextChanged`), kiểm tra dữ liệu đầu vào, `Toast`, `AlertDialog` xác nhận, `DatePickerDialog`, `TimePickerDialog`. |
| **Bài 7 — Fragment & MVVM** | `FragmentContainerView` + `MaterialToolbar`, kiểm tra `if (savedInstanceState == null)`, `setReorderingAllowed(true)`, `addToBackStack(null)`, Backing Property `_binding = null` trong `onDestroyView()`, **Fragment Result API** (`setFragmentResult` / `setFragmentResultListener` trong `onCreate()`), không tạo constructor có tham số cho Fragment, chia sẻ ViewModel qua `activityViewModels()`. |
| **Bài 8 — RecyclerView & ListAdapter** | `RecyclerView` + `ViewHolder` (ViewBinding) + `LinearLayoutManager`, `ListAdapter` + `DiffUtil.ItemCallback` + `submitList()`, Lambda Callback, trạng thái danh sách rỗng (`layoutEmpty`), `FloatingActionButton`, tách hoàn toàn `RecyclerView` khỏi `ScrollView` dọc và không khởi tạo lại Adapter khi cập nhật dữ liệu. |
| **Bài 9 — Room Database & MVVM** | 3 trụ cột Room (`@Entity` khóa chính tự tăng `Long` + khóa ngoại `ForeignKey` + chỉ mục `Index`, `@Dao` với `@Insert`/`@Update`/`@Delete`/`@Query` + `suspend fun` + `Flow`, `@Database` Singleton `@Volatile` + `synchronized` + `applicationContext`), KSP Compiler, **Internal Storage** (`filesDir`) lưu ảnh đại diện, luồng một chiều UDF (`View → ViewModel → private Repository → DAO`), `CoStudyViewModelFactory`, `asLiveData(Dispatchers.IO)` + `observe(viewLifecycleOwner)` và `viewModelScope.launch(Dispatchers.IO)`. |

> **Lưu ý về phần REST API / Retrofit 2 (Bài 9):** Dự án được thiết kế chạy hoàn toàn ngoại tuyến bằng Room Database trên thiết bị (không dùng máy chủ backend), nên không khai báo thêm thư viện Retrofit 2 thừa.

---

## 4. Cấu trúc mã nguồn chính (`app/src/main/java/com/ute/co_study/`)

- `model/`
  - `Role.kt`: hằng số vai trò (`LEARNER`, `MODERATOR`, `ADMIN`) và trạng thái nghiệp vụ.
  - `Entities.kt`: 7 bảng Room (`Account`, `Skill`, `Connection`, `StudySession`, `ChatMessage`, `Report`, `Review`).
  - `LearningProgress.kt`: tính chuỗi ngày học tập và huy hiệu.
- `data/`
  - `CoStudyDao.kt`: các hàm CRUD (`@Insert`, `@Update`, `@Delete`, `@Query`) và `Flow`.
  - `CoStudyDatabase.kt`: Room Database Singleton (`costudy_database.db`).
- `repository/`
  - `CoStudyRepository.kt`: xử lý nghiệp vụ, kiểm tra quyền theo vai trò và tạo dữ liệu mẫu lần đầu.
- `viewmodel/`
  - `CoStudyViewModel.kt`, `CoStudyViewModelFactory.kt`: quản lý `LiveData` và thực thi Coroutines trên `Dispatchers.IO`.
- `utils/`
  - `ViewExtensions.kt`: các hàm mở rộng Kotlin cho `Context`, `View`, `EditText`, hộp thoại xác nhận, định dạng ngày/nhãn và lưu ảnh vào `filesDir`.
- `ui/`
  - `auth/`: `LoginActivity`, `RegisterActivity`, `AuthIntentKeys`.
  - `learner/`: `LearnerActivity`, `PartnerListFragment`, `PartnerDetailFragment`, `ChatFragment`, `SessionListFragment`, `LearnerProfileFragment`, `LearnerDialogs`.
  - `moderator/`: `ModeratorActivity`, `ModerationListFragment`, `ReportDetailFragment`.
  - `admin/`: `AdminActivity`, `AdminAccountsFragment`, `AdminSkillsFragment`, `SkillDialogFragment`.
  - `adapter/`: `CourseAdapters.kt` (`CardListAdapter`, `AdminAccountAdapter`, `SessionListAdapter`, `ChatMessageAdapter`).

Các ảnh thiết kế tham khảo trong thư mục `figma/` được giữ nguyên để đối chiếu giao diện.

---

## 5. Kiểm thử

### Kiểm thử tự động

```powershell
# Biên dịch APK Debug và chạy Unit Test (LearningProgressTest)
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest

# Chạy kiểm thử Room trên máy ảo / thiết bị Android (RoomWorkflowTest)
.\gradlew.bat :app:connectedDebugAndroidTest
```

### Kịch bản kiểm thử thủ công đề xuất

1. **Phân quyền đăng nhập**: chọn lần lượt tài khoản `anh@costudy.local` → vào `LearnerActivity`; đăng xuất → chọn `mod@costudy.local` → vào `ModeratorActivity`; đăng xuất → chọn `admin@costudy.local` → vào `AdminActivity`.
2. **Luồng Học viên**: đăng nhập Anh → chọn Bình → gửi lời mời kết nối → đăng xuất sang Bình → chấp nhận lời mời → mở **Nhắn tin** gửi tin và **Đề xuất lịch học** → đăng xuất sang Anh để xem tin nhắn và xác nhận lịch.
3. **Luồng Kiểm duyệt & Quản trị**: đăng nhập Kiểm duyệt viên → mở báo cáo mẫu → chọn **Chuyển Quản trị** → đăng xuất sang Quản trị viên → mở tab **Báo cáo** để xử lý dứt điểm, thử khóa/mở khóa tài khoản ở tab **Tài khoản** và thêm/sửa/xóa kỹ năng ở tab **Kỹ năng**.
