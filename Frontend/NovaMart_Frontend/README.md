# NovaMart Front-end

Giao diện front-end cho đề tài **Xây dựng website kinh doanh thiết bị công nghệ tích hợp AI tư vấn sản phẩm và thanh toán trực tuyến NovaMart**.

## 1. Nền tảng và công nghệ

- React 19.0.0 + React DOM 19.0.0
- Vite 6.4.6
- React Router DOM 7.18.6
- Zustand 5.0.2 (trạng thái phía trình duyệt, giỏ CUSTOMER đồng bộ qua API)
- Lucide React 0.468.0 (biểu tượng)
- JavaScript ES Modules, CSS3 responsive
- Node.js 20.x hoặc từ 22 trở lên, npm

## 2. Template tham chiếu miễn phí

Đồ án chọn **danilo62x/ecommerce-react** làm mẫu tham chiếu cấu trúc trải nghiệm cửa hàng: trang chủ, danh mục có bộ lọc, tìm kiếm, chi tiết sản phẩm, giỏ hàng và checkout. Kho tham chiếu công bố giấy phép MIT và stack React 19 + Vite 6. Phần NovaMart trong thư mục này là mã nguồn giao diện được tổ chức lại theo nhận diện premium và mô hình dữ liệu/kiến trúc đã thiết kế ở Chương 3; không chứa mã nguồn backend của kho tham chiếu.

Repository tham chiếu: https://github.com/danilo62x/ecommerce-react

## 3. Chạy dự án

```bash
npm ci
cp .env.example .env
npm run dev
```

Mở địa chỉ Vite hiển thị trong terminal (mặc định `http://localhost:5173`).

Để chạy cùng Backend và listener SePay Test Mode, dùng `Start-SePayDemo.ps1` tại thư mục gốc. Khi phát triển Frontend riêng, từ `Backend/NovaMart_Backend` có thể khởi động Backend bằng cấu hình DPAPI đã lưu.

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\scripts\Start-NovaMart.ps1
```

Trong một PowerShell khác tại thư mục Frontend, chạy `npm.cmd run dev -- --strictPort`. Với cấu hình mục 4, mở `http://localhost:5173/san-pham` sau khi Backend cổng 8080 đã sẵn sàng. Nếu máy báo lỗi kết nối, kiểm tra `http://localhost:8080/api/v1/products` và `http://localhost:8080/api/v1/categories`.

Tạo bản build:

```bash
npm run build
npm run preview
```

## 4. Cấu hình kết nối Spring Boot

Sửa `.env`:

```env
VITE_API_BASE_URL=http://localhost:8080/api/v1
VITE_DEMO_MODE=false
```

Trong bản nghiệm thu, giữ `VITE_DEMO_MODE=false`. Khi Backend chưa chạy, kiểm tra dịch vụ MySQL80 và khởi động Spring Boot trước khi tải lại trang. Chế độ offline có cấu hình `VITE_DEMO_MODE=true` dành cho bản minh họa riêng. Khi đổi chế độ, khởi động lại Vite hoặc build lại. [Request, response và CORS](docs/API_CONTRACT.md) · [Cài đặt Windows và tài khoản demo](../../docs/handover/final/DEPLOYMENT_V7.md).

**Không đặt Gemini API Key, JWT secret, mật khẩu DB hoặc khóa thanh toán trong biến `VITE_*`.** Các bí mật phải được giữ ở backend.

## 5. Màn hình và chức năng đã dựng ở lớp giao diện

- `/`: Trang chủ premium, danh mục, sản phẩm nổi bật, khu vực giới thiệu AI.
- `/san-pham`: Tìm kiếm, lọc theo danh mục/giá/thương hiệu, sắp xếp, grid/list, phân trang.
- `/san-pham/:slug`: Chi tiết, ảnh, giá, thông số, tồn kho, thêm giỏ/mua ngay.
- `/gio-hang`: Giỏ đồng bộ theo tài khoản CUSTOMER, chỉnh số lượng, xóa sản phẩm và báo giá NOVA10/TECH5.
- `/thanh-toan`: Thông tin người nhận, COD và SePay VietQR Test Mode.
- `/don-hang` và `/don-hang/:id`: Lịch sử, chi tiết, hủy đơn đủ điều kiện, xem VietQR và thử lại lượt SePay đủ điều kiện.
- Nova Assistant hiển thị thẻ sản phẩm, bảng so sánh, điều kiện tương thích và nguồn kỹ thuật. Khách đã đăng nhập có thể thêm một sản phẩm vào giỏ ngay trong hội thoại qua API giỏ đang dùng. Widget có chế độ mở rộng trên desktop, vùng cuộn riêng và bố cục mobile.
- `/admin`: Quản trị sản phẩm, đơn hàng và thống kê qua API với vai trò ADMIN. Bản demo cục bộ nằm ở `/admin-demo`.

## 6. Trạng thái tích hợp

Hồ sơ nghiệm thu Tuần 7 gồm bốn nhóm kiểm thử, ảnh Chrome, kết quả Gemini thật và đối chiếu MySQL. [Tổng kết Giai đoạn 4](docs/evidence/week7/phase4/FINAL_TEST_SUMMARY.md).

Ở chế độ API, Frontend đọc catalog từ Backend MySQL và hỗ trợ `/dang-nhap`, `/dang-ky`, `/tai-khoan` và `/admin`. Route `/admin` yêu cầu phiên đăng nhập hợp lệ với vai trò ADMIN. CRUD sản phẩm dùng API và thao tác ngừng bán giữ sản phẩm trong MySQL. Chế độ demo có màn hình quản trị cục bộ tại `/admin-demo`.

Bản nghiệm thu V7 lưu giỏ, đơn hàng và kết quả thanh toán trong MySQL. SePay Test Mode gửi webhook đã ký qua listener để Backend xác minh thanh toán. Nova Assistant kết nối Gemini qua Backend trong chế độ API. [Cấu hình Gemini phía Backend](../../Backend/NovaMart_Backend/README.md#cấu-hình-gemini) · [Kết quả Tuần 6](docs/evidence/week6/TEST_CASES.md) · [Kiến trúc AI cuối cùng](../../docs/handover/week7/AI_ARCHITECTURE_FINAL.md).

Để trải nghiệm Actionable UI, chạy Spring Boot và Vite như hướng dẫn trên, mở **Hỏi Nova**, rồi hỏi giá hoặc so sánh sản phẩm. Dùng tài khoản CUSTOMER để thêm hàng và mở **Xem giỏ hàng** từ thông báo xác nhận. [Minh chứng Giai đoạn 3](docs/evidence/week7/phase3/PHASE3_BROWSER_EVIDENCE.md).

## 7. Git gợi ý

```bash
git init
git add .
git commit -m "chore(frontend): khoi tao React Vite cho NovaMart"
git add src/components src/pages src/index.css
git commit -m "feat(frontend): xay dung giao dien cua hang premium"
git add src/services src/store src/data
 git commit -m "feat(frontend): them gio hang va lop tich hop API"
```

Nên tạo repository riêng cho đồ án, không đưa `.env` thật hoặc secret lên GitHub.
