# 0004 — Phân quyền nhân viên bằng mã quyền trên vai trò cố định

## Bối cảnh

`Role` chỉ có `CUSTOMER | ADMIN`, mọi route quản trị chặn bằng `requireRole('ADMIN')`, và app
Android chỉ có hai graph. Cửa hàng cần nhân viên vận hành đơn hàng, sản phẩm và kho nhưng không
được thấy doanh thu/lãi, không được xoá sản phẩm và không quản lý tài khoản. Hai lựa chọn đã cân
nhắc: thêm `STAFF` rồi liệt kê role ở từng route (app phải chép lại ma trận), hoặc RBAC đầy đủ với
bảng role/permission trong DB (phải xây màn soạn role — không cần cho một cửa hàng).

## Quyết định

- Thêm `Role.STAFF`; vai trò vẫn cố định trong enum, không có bảng role/permission.
- Mọi route quản trị chặn bằng `requirePermission(...)` với mã quyền khai báo một chỗ ở
  `server/src/lib/permissions.ts` (`ROLE_PERMISSIONS`); `requireRole` bị xoá.
- `PublicUser` trả thêm `permissions: Permission[]`; app dựng tab, drawer và nút từ danh sách đó
  thay vì giữ bản sao ma trận. App chỉ giữ các hằng chuỗi (`core/model/Permission.kt`).
- Vai trò được đọc từ row `User` mỗi request (JWT chỉ mang `sub`), nên đổi vai trò có hiệu lực ở
  request kế tiếp; app phải gọi lại `/me` để đổi UI.
- `STAFF`: đơn hàng (đọc/ghi), sản phẩm (đọc/ghi, **không xoá**), kho (đọc/ghi), danh mục (chỉ
  đọc), báo cáo vận hành (tồn thấp, đơn theo trạng thái). `ADMIN`: toàn bộ, gồm báo cáo tiền,
  ghi danh mục, xoá sản phẩm và quản lý tài khoản.
- Tài khoản nhân viên do `ADMIN` tạo trong app (`POST /admin/users`) hoặc đổi vai trò user có sẵn
  (`PATCH /admin/users/:id/role`); không ai tự đổi vai trò của mình.

## Hệ quả

- Dashboard là màn doanh thu nên `STAFF` không có tab này; graph của `STAFF` bắt đầu ở Đơn hàng.
- Thêm quyền mới: khai báo mã + gán cho role + (nếu UI cần) thêm hằng ở `Permission.kt`; không
  phải sửa từng route.
- Mã quyền là hợp đồng chuỗi giữa hai phía; đổi tên mã phải đổi cả server và app.
- Nhân viên đang đăng nhập khi bị đổi vai trò vẫn thấy UI cũ đến khi app gọi lại `/me`; server đã
  chặn ngay từ request kế tiếp.
