# Co-Study — Ứng dụng Ghép cặp Học tập (Android Kotlin + XML Views)

Ứng dụng Android học phần **Lập trình thiết bị di động**, giúp sinh viên tìm bạn học phù hợp, trao đổi kỹ năng, lên lịch học cùng nhau và duy trì chuỗi ngày học tập. Dự án được xây dựng theo kiến trúc **MVVM + Room Database** chạy hoàn toàn **ngoại tuyến** (lưu trữ bền vững trên thiết bị, không cần backend, máy chủ hay kết nối Internet).

---

## 1. Hướng dẫn chạy ứng dụng

1. Mở thư mục dự án bằng **Android Studio**, chờ **Gradle Sync** hoàn tất.
2. Chọn module `app` và nhấn **Run** trên máy ảo hoặc thiết bị Android (API 24 / Android 7.0 trở lên).
3. Cấu hình hiện tại: AGP `9.3.3`, Gradle `9.5.0`, Kotlin `2.3.20`, `compileSdk`/`targetSdk` `37`, `minSdk` `24`.

### Tài khoản mẫu (tự tạo lần đầu trong Room)

Tất cả tài khoản mẫu dùng chung mật khẩu **`123456`** (có sẵn `RadioGroup` chọn nhanh ngay trên màn hình Đăng nhập):

| Email | Mật khẩu | Vai trò (`role`) | Giao diện đích |
| :--- | :--- | :--- | :--- |
| `anh@costudy.local` | `123456` | `LEARNER` (Học viên) | `LearnerActivity` |
| `binh@costudy.local` | `123456` | `LEARNER` (Học viên) | `LearnerActivity` |
| `mod@costudy.local` | `123456` | `MODERATOR` (Kiểm duyệt viên) | `ModeratorActivity` |
| `admin@costudy.local` | `123456` | `ADMIN` (Quản trị viên) | `AdminActivity` |

> Đây là dữ liệu đăng nhập cục bộ phục vụ học tập trên thiết bị, không sử dụng mật khẩu thật.

---

## 2. Đăng nhập phân quyền & 3 giao diện theo vai trò

- **Đăng nhập phân quyền (`LoginActivity`) & Đăng ký (`RegisterActivity`)**:
  - Xác thực email, mật khẩu và trạng thái khóa tài khoản trong Room Database (`costudy_database.db`).
  - Biểu mẫu `TextInputLayout` (Material 3) có nhãn nổi, nút ẩn/hiện mật khẩu và báo lỗi trực tiếp trên từng trường.
  - Dựa vào trường `role` để điều hướng bằng **Explicit Intent** vào đúng giao diện với tông màu nhận diện riêng:
    - `LEARNER` → `LearnerActivity` (xanh ngọc `#0F766E`)
    - `MODERATOR` → `ModeratorActivity` (hổ phách `#B45309`)
    - `ADMIN` → `AdminActivity` (xanh dương `#1D4ED8`)
  - Đăng ký tài khoản Học viên mới dùng **Activity Result API (`StartActivityForResult`)**, tự điền lại email sau khi tạo thành công.

- **Giao diện Học viên — `LearnerActivity` (5 tab dạng pill: Trang chủ · Ghép cặp · Tin nhắn · Lịch học · Cá nhân)**:
  - **Trang chủ (`LearnerHomeFragment`)**: lời chào kèm ảnh đại diện cắt tròn, banner mở nhanh Ghép cặp, thẻ Streak 7 ngày (`T2–CN`), gợi ý bạn học phù hợp và buổi học sắp tới gần nhất.
  - **Ghép cặp (`PartnerListFragment`, `PartnerDetailFragment`)**: tìm kiếm theo tên/kỹ năng có nút xóa nhanh; lọc bằng `ChipGroup` (*Tất cả*, *Lời mời & Kết nối* và lọc nhanh theo danh mục kỹ năng); thẻ bạn học hiển thị ảnh đại diện cắt tròn (`ShapeableImageView`), nhãn kỹ năng *Chia sẻ* / *Muốn học*, trạng thái kết nối hoặc `% phù hợp`, điểm đánh giá trung bình từ bảng `Review`; gửi/chấp nhận/từ chối lời mời, gửi email qua **Implicit Intent (`ACTION_SENDTO`)**, gửi báo cáo vi phạm.
  - **Tin nhắn (`ChatListFragment`, `ChatFragment`)**: danh sách cuộc trò chuyện với bạn học đã kết nối kèm tin nhắn cuối và thời gian; màn hình trò chuyện bong bóng căn trái/phải lưu trong Room, tự ẩn thanh tab đáy khi mở hội thoại (đổi tài khoản trên cùng thiết bị để phản hồi).
  - **Lịch học (`SessionListFragment`)**: dải lịch tuần 7 ngày (`T2–CN`) có chấm đánh dấu ngày có lịch và lọc nhanh theo ngày; bộ chuyển đổi *Sắp tới / Đã hoàn thành*; thẻ buổi học kiểu Timeline theo màu trạng thái; đề xuất lịch (`DatePickerDialog` + `TimePickerDialog`), xác nhận, hủy, hoàn thành sau giờ kết thúc và đánh giá 1–5 sao bằng `RatingBar` (mỗi người 1 lần/buổi).
  - **Cá nhân (`LearnerProfileFragment`)**: ảnh đại diện cắt tròn chọn bằng `ActivityResultContracts.GetContent()` (lưu vào **Internal Storage** `filesDir`); **thẻ Streak cam đào có dòng 7 ngày học trong tuần (`T2–CN`)**, 3 thẻ KPI (*Chuỗi hiện tại / Kỷ lục / Buổi đã học*), bộ huy hiệu (`Chuỗi 3/7/30 ngày`, `5 buổi cùng bạn`); form `TextInputLayout` kèm chip kỹ năng chạm để thêm/bớt nhanh.

- **Giao diện Kiểm duyệt viên — `ModeratorActivity`**:
  - 3 thẻ KPI hàng đợi báo cáo (*Mới tiếp nhận / Đang xử lý / Chuyển Quản trị*).
  - Tìm kiếm và lọc báo cáo bằng `ChipGroup` (*Tất cả / Cần xử lý / Đã đóng*).
  - Xem chi tiết báo cáo, nhập ghi chú và cập nhật trạng thái (*Tiếp nhận xử lý*, *Chuyển Quản trị*, *Đã xử lý*, *Bác bỏ*). Báo cáo đã chuyển cấp (`ESCALATED`) chỉ Quản trị viên mới có quyền xử lý tiếp.

- **Giao diện Quản trị viên — `AdminActivity` (3 tab dạng pill: Tài khoản · Kỹ năng · Báo cáo)**:
  - **Tài khoản**: 3 thẻ KPI (*Tổng tài khoản / Hoạt động / Đang khóa*), tìm kiếm và khóa/mở khóa tài khoản bằng `SwitchMaterial` kèm hộp thoại xác nhận (không cho tự khóa chính mình).
  - **Kỹ năng**: thêm, sửa tên (`SkillDialogFragment` qua `FloatingActionButton`) và xóa danh mục kỹ năng.
  - **Báo cáo**: theo dõi và xử lý toàn bộ báo cáo, bao gồm báo cáo được Kiểm duyệt viên chuyển cấp.

---

## 3. Ánh xạ nội dung bài học đã áp dụng

| Bài giảng | Nội dung đã áp dụng trong dự án |
| :--- | :--- |
| **Bài 2 — Kotlin (XML Views)** | `data class` + `copy()`, Null Safety (`?.`, `?:`), `lateinit var`, `by lazy`, Scope Functions (`apply`, `let`, `with`, `run`), Extension Functions & Higher-Order Function (`toast`, `show`, `gone`, `visibleIf`, `trimmedText`, `showConfirmDialog`, `bindAvatar` trong `utils/ViewExtensions.kt`), ViewBinding (`viewBinding = true`). |
| **Bài 3 — Activity & Intent** | Khai báo Activity trong `AndroidManifest.xml` (`exported`), `onSaveInstanceState` giữ trạng thái khi xoay màn hình, **Explicit Intent** phân quyền + `FLAG_ACTIVITY_NEW_TASK \| FLAG_ACTIVITY_CLEAR_TASK` khi đăng xuất, **Implicit Intent** gửi email (kiểm tra `resolveActivity`), **Activity Result API** (`StartActivityForResult` cho Đăng ký & `GetContent` chọn ảnh). |
| **Bài 4 — Views & Layouts** | `ConstraintLayout` làm bố cục chính phẳng, `LinearLayout` chia tỉ lệ `layout_weight` + `0dp`, Widgets Material 3 (`TextView`, `TextInputLayout`/`TextInputEditText`, `MaterialButton`, `ShapeableImageView`, `MaterialCardView`, `ChipGroup`, `RadioGroup`, `CheckBox`, `SwitchMaterial`, `RatingBar`), đơn vị chuẩn `dp`/`sp`, quản lý tài nguyên sạch tại `strings.xml`, `colors.xml`, `dimens.xml`, `styles.xml`. |
| **Bài 5 — Tương tác người dùng** | Tìm kiếm thời gian thực (`doAfterTextChanged`), lọc bằng `ChipGroup`, kiểm tra dữ liệu đầu vào trước khi đóng Dialog (`setOnShowListener`), `Toast`, `AlertDialog` xác nhận, `DatePickerDialog`, `TimePickerDialog`. |
| **Bài 7 — Fragment & MVVM** | `FragmentContainerView`, kiểm tra `if (savedInstanceState == null)`, `setReorderingAllowed(true)`, `addToBackStack(null)`, Backing Property `_binding = null` trong `onDestroyView()`, **Fragment Result API** (`setFragmentResult` / `setFragmentResultListener` trong `onCreate()`), không tạo constructor có tham số cho Fragment, chia sẻ ViewModel qua `activityViewModels()`. |
| **Bài 8 — RecyclerView & ListAdapter** | `RecyclerView` + `ViewHolder` (ViewBinding) + `LinearLayoutManager`, `ListAdapter` + `DiffUtil.ItemCallback` + `submitList()`, Lambda Callback, trạng thái danh sách rỗng (`layoutEmpty`), `FloatingActionButton`, tách hoàn toàn `RecyclerView` khỏi `ScrollView` dọc và không khởi tạo lại Adapter khi cập nhật dữ liệu. |
| **Bài 9 — Room Database & MVVM** | 3 trụ cột Room (`@Entity` khóa chính tự tăng `Long` + khóa ngoại `ForeignKey` + chỉ mục `Index`, `@Dao` với `@Insert`/`@Update`/`@Delete`/`@Query` + `suspend fun` + `Flow`, `@Database` Singleton `@Volatile` + `synchronized` + `applicationContext`), KSP Compiler, **Internal Storage** (`filesDir`) lưu ảnh đại diện, luồng một chiều UDF (`View → ViewModel → private Repository → DAO`), `CoStudyViewModelFactory`, `asLiveData(Dispatchers.IO)` + `observe(viewLifecycleOwner)` và `viewModelScope.launch(Dispatchers.IO)`. |

> **Lưu ý về phần REST API / Retrofit 2 (Bài 9):** Dự án được thiết kế chạy hoàn toàn ngoại tuyến bằng Room Database trên thiết bị (không dùng máy chủ backend), nên không khai báo thêm thư viện Retrofit 2 thừa.

---

## 4. Cấu trúc mã nguồn chính (`app/src/main/java/com/ute/co_study/`)

- `model/`
  - `Role.kt`: hằng số vai trò (`LEARNER`, `MODERATOR`, `ADMIN`) và trạng thái nghiệp vụ.
  - `Entities.kt`: 7 bảng Room (`Account`, `Skill`, `Connection`, `StudySession`, `ChatMessage`, `Report`, `Review`).
  - `LearningProgress.kt`: tính chuỗi ngày học tập, trạng thái 7 ngày trong tuần (`T2–CN`) và huy hiệu.
- `data/`
  - `CoStudyDao.kt`: các hàm CRUD (`@Insert`, `@Update`, `@Delete`, `@Query`) và `Flow`.
  - `CoStudyDatabase.kt`: Room Database Singleton (`costudy_database.db`).
- `repository/`
  - `CoStudyRepository.kt`: xử lý nghiệp vụ, kiểm tra quyền theo vai trò và tạo dữ liệu mẫu lần đầu.
- `viewmodel/`
  - `CoStudyViewModel.kt`, `CoStudyViewModelFactory.kt`: quản lý `LiveData` và thực thi Coroutines trên `Dispatchers.IO`.
- `utils/`
  - `ViewExtensions.kt`: các hàm mở rộng Kotlin cho `Context`, `View`, `EditText`, hộp thoại xác nhận, định dạng ngày/giờ/nhãn, hiển thị avatar tròn, tính `% phù hợp` kỹ năng và lưu ảnh vào `filesDir`.
- `ui/`
  - `auth/`: `LoginActivity`, `RegisterActivity`, `AuthIntentKeys`.
  - `learner/`: `LearnerActivity`, `LearnerHomeFragment`, `PartnerListFragment`, `PartnerDetailFragment`, `ChatListFragment`, `ChatFragment`, `SessionListFragment`, `LearnerProfileFragment`, `LearnerDialogs`.
  - `moderator/`: `ModeratorActivity`, `ModerationListFragment`, `ReportDetailFragment`.
  - `admin/`: `AdminActivity`, `AdminAccountsFragment`, `AdminSkillsFragment`, `SkillDialogFragment`.
  - `adapter/`: `CourseAdapters.kt` (`PartnerListAdapter`, `ConversationListAdapter`, `CardListAdapter`, `AdminAccountAdapter`, `SessionListAdapter`, `ChatMessageAdapter`).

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
2. **Luồng Học viên**: đăng nhập Anh → chọn Bình → gửi lời mời kết nối → đăng xuất sang Bình → chấp nhận lời mời → mở **Nhắn tin** gửi tin và **Đề xuất lịch học** → đăng xuất sang Anh để xem tin nhắn, xác nhận lịch, hoàn thành và đánh giá.
3. **Luồng Kiểm duyệt & Quản trị**: đăng nhập Kiểm duyệt viên → mở báo cáo mẫu → chọn **Chuyển Quản trị** → đăng xuất sang Quản trị viên → mở tab **Báo cáo** để xử lý dứt điểm, thử khóa/mở khóa tài khoản ở tab **Tài khoản** và thêm/sửa/xóa kỹ năng ở tab **Kỹ năng**.

---

## 6. Thành viên dự án

| Thành viên | Vai trò phụ trách | Đóng góp chính trong dự án |
| :--- | :--- | :--- |
| **Huỳnh Ngọc Anh** | Học viên (`LEARNER`) & Điều phối | Quản lý Trello, thiết kế luồng Học viên (hồ sơ, ghép cặp, trò chuyện, lịch học, đánh giá, chuỗi học tập & huy hiệu), hợp nhất kiến trúc MVVM + Room và chuẩn hóa giao diện. |
| **Bùi Tá Lanh** | Kiểm duyệt viên (`MODERATOR`) | Xây dựng luồng kiểm duyệt báo cáo (tổng quan hàng đợi, tìm kiếm/lọc báo cáo, chi tiết báo cáo, tiếp nhận xử lý, bác bỏ và chuyển cấp Quản trị viên — nhánh `Lanh`). |
| **Đặng Thái Nguyên** | Quản trị viên (`ADMIN`) | Xây dựng khung quản trị và phân quyền (quản lý tài khoản, khóa/mở khóa, quản lý danh mục kỹ năng, xử lý báo cáo chuyển cấp và quy trình quản trị — nhánh `ThaiNguyen`). |

> Trong đợt chuẩn hóa kiến trúc **MVVM + Room** (từ commit `a1e377f`), các chức năng cốt lõi của cả 3 vai trò (Học viên, Kiểm duyệt viên, Quản trị viên) đều được giữ lại và kết nối chung trên Room Database; các màn hình prototype rời rạc ban đầu của các nhánh `Lanh` và `ThaiNguyen` vẫn được lưu nguyên vẹn trong lịch sử Git.

---

## 7. Liên kết dự án

- [Mã nguồn Co-Study trên GitHub](https://github.com/HuynhNAnh/Co-Study)
- [Thiết kế và prototype Co-Study trên Figma](https://www.figma.com/design/iTZkd0nWiIRL7BymVElCja/Co-Study?m=auto&t=DIT3j7JqIclm1wUl-6)
- [Bảng phân công công việc trên Trello](https://trello.com/b/pCVt8mXD/126ltdd01co-study-%E1%BB%A9ng-d%E1%BB%A5ng-k%E1%BA%BFt-n%E1%BB%91i-va-ghep-c%E1%BA%B7p-h%E1%BB%8Dc-t%E1%BA%ADp-cho-sinh-vien)
- [Tài liệu tham khảo của dự án](https://docs.google.com/document/d/1Ab1jf46Tx87avLxAyYE_pUHTrtohG1Lg/edit?usp=sharing&ouid=105692628120061086882&rtpof=true&sd=true)
