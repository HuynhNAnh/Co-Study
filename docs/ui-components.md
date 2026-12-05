# Bộ giao diện dùng chung — Co-Study

Nguyên và Lanh dùng các tài nguyên bên dưới khi cập nhật Admin/Kiểm duyệt. User đã đọc màu từ cùng `res/values/colors.xml`; không tạo bảng màu riêng theo vai trò.

| Vai trò giao diện | Tài nguyên | Giá trị |
| --- | --- | --- |
| Hành động chính, tab chọn | `@color/co_study_green` | `#0F766E` |
| Nhấn phụ | `@color/co_study_teal_bright` | `#14B8A6` |
| Streak và thành tích | `@color/co_study_coral` | `#F97360` |
| Nền màn hình | `@color/co_study_surface` | `#F8FAFC` |
| Chữ chính / chữ phụ | `co_study_ink` / `co_study_muted` | `#0F172A` / `#64748B` |
| Thẻ tích cực / kỹ năng / thiết kế | `co_study_mint` / `co_study_sky` / `co_study_lavender` | Mint / xanh nhạt / tím nhạt |
| Nền streak | `co_study_peach` | `#FFEDE5` |
| Bo góc thẻ | `@dimen/co_study_radius_card` | `22dp` |
| Khoảng cách | `co_study_space_4` … `co_study_space_28` | Thang 4–28dp |

Các màu pastel dùng làm nền, đi cùng chữ đậm đủ rõ. Trạng thái luôn có nhãn chữ; cảnh báo/lỗi dùng tài nguyên nguy hiểm đang có, không chỉ thay màu để biểu đạt.

## Thành phần XML đang dùng

- Theme: `Theme.CoStudy`; phong cách sáng đã được áp dụng cả khi hệ thống ở chế độ tối.
- Nút chính: `Widget.CoStudy.Button.Primary`; nút phụ: `Widget.CoStudy.Button.Outlined`.
- Thẻ: `Widget.CoStudy.Auth.Card` kết hợp nền `bg_co_study_card` hoặc nền trạng thái tương ứng.
- Chữ: `TextAppearance.CoStudy.Title`, `Body`, `Subtitle`, `Label`.
- Thanh điều hướng cũ: `view_learner_navigation.xml`, `view_moderation_navigation.xml`; khu vực User mới dùng `online_tabs` và cùng màu chọn.

Ví dụ nút hành động trong màn của nhân sự:

```xml
<com.google.android.material.button.MaterialButton
    android:id="@+id/submit_button"
    style="@style/Widget.CoStudy.Button.Primary"
    android:text="@string/your_action_label" />
```

Mỗi màn cần có đang tải, rỗng, lỗi/thử lại và kết quả sau thao tác. Giữ mục tiêu chạm tối thiểu 48dp; dùng chiều cao co giãn để nhãn dài/chữ lớn không bị cắt. Tránh chép cứng màu/định danh dữ liệu vào layout.

Phần User kết nối thật dùng host XML `activity_user_online.xml`, bộ hàm tạo view trong `OnlineLearnerActivity` và dữ liệu qua `UserViewModel`. Ô soạn chat nằm ở `online_actions` ngoài vùng cuộn; khi dựng màn tương tự, giữ ô nhập/thao tác chính tránh bị đẩy vào lịch sử.
