# Ảnh sản phẩm gắn màu bằng chuỗi trên chính ảnh

Mỗi màu của một sản phẩm có thể có một ảnh riêng, nhưng Stylo không tạo bảng `ProductColor`.
`ProductImage` nhận thêm cột `color` (NULL = ảnh chung cho mọi màu), unique theo
`(product_id, color)`, và giá trị này chính là chuỗi `ProductVariant.color` của sản phẩm.

## Considered Options

- **Bảng `ProductColor` + FK từ variant và ảnh.** Chuẩn hoá hơn, nhưng `variant.color` đang là
  chuỗi tự do được dùng trong filter catalog, snapshot `OrderItem`, SKU seed và bộ chọn màu của
  app; đổi sang FK phải migrate cả 185 sản phẩm seed mà người dùng không thấy khác biệt gì.
- **`ProductVariant.imageUrl`.** Cùng một màu có nhiều size nên ảnh bị lặp theo từng variant và
  chắc chắn lệch khi admin sửa một size.

## Consequences

- Gán màu cho ảnh (`PATCH /admin/products/:id/images/:imageId`) chỉ chấp nhận màu đang có trong
  variant của sản phẩm và lưu đúng cách viết của variant; mỗi màu tối đa một ảnh.
- Đổi tên hoặc xoá màu không đồng bộ tag ảnh: ảnh có thể mồ côi, admin thấy cảnh báo, PDP rơi về
  ảnh chung. Gộp hai màu không tạo xung đột unique.
- Seed mặc định gán cùng một file ảnh cho ảnh chung và từng màu; sản phẩm demo có ảnh riêng cho
  màu thì khai báo `colorImages` trong `catalog.json`. Nhiều row `ProductImage` vẫn có thể trỏ
  chung một `url`, nên xoá ảnh chỉ unlink file khi không còn row nào trỏ tới `url` đó.
- PDP lọc ảnh theo `color` ở client: ảnh của màu đang chọn đứng trước, sau đó ảnh chung, và các
  trang trùng `url` được gộp (sản phẩm chưa có ảnh riêng cho màu vẫn dùng chung file với ảnh chung).
