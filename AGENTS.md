# Quy ước dự án `tutorhub-sessions` (AGENTS.md)

Tài liệu này là tập quy ước kỹ thuật bắt buộc cho mọi tác nhân (agent) và lập trình viên khi làm việc trên dự án `tutorhub-sessions`. Mọi quy ước đều đi kèm lệnh kiểm chứng cụ thể.

---

## 1. Công nghệ, kiến trúc và cổng dịch vụ
- **Ngăn xếp công nghệ:** Java 17, Spring Boot 3 (3.3.5), Spring Data JPA, MySQL 8, React 18 + Vite 5.
- **Cổng chạy mặc định:** Backend chạy tại `http://localhost:8080`, Frontend chạy tại `http://localhost:5173` (Vite proxy `/api` sang `http://localhost:8080`).
- **Cách kiểm:** Chạy `java -version` (kết quả `17.x`), `node -v` (Node 18+), và khi dịch vụ đang bật chạy `curl -s http://localhost:8080/api/health` (kết quả `{"ok":true,"today":"2026-12-23"}`) cùng `curl -s -o /dev/null -w "%{http_code}" http://localhost:5173` (kết quả `200`).

## 2. Cách chạy và build dự án
- **Backend:** Luôn dùng Gradle Wrapper có sẵn trong `tutorhub-sessions/backend/` (`./gradlew` trên macOS/Linux, `.\gradlew.bat` trên Windows); không cài đặt Gradle hệ thống. Luôn đứng trong thư mục `tutorhub-sessions/backend/` khi chạy backend để nạp đúng `../.env`.
- **Frontend:** Chạy lệnh npm trong `tutorhub-sessions/frontend/`.
- **Cách kiểm:**
  - Tại `tutorhub-sessions/backend/`: chạy `./gradlew build` (Windows: `.\gradlew.bat build`) → kết thúc `BUILD SUCCESSFUL` với mã thoát `0`.
  - Tại `tutorhub-sessions/frontend/`: chạy `npm run build` → kết thúc không có lỗi với mã thoát `0`.

## 3. Quản lý ngày hệ thống (`TUTORHUB_TODAY`)
- Mọi logic nghiệp vụ liên quan đến ngày hiện tại **bắt buộc** lấy qua `SessionService.getToday()` (đọc property `tutorhub.today` ánh xạ từ biến `TUTORHUB_TODAY` trong `tutorhub-sessions/.env`).
- **Cấm** dùng `LocalDate.now()` trong toàn bộ mã nguồn nghiệp vụ (`backend/src/main`).
- **Cấm** sửa giá trị `TUTORHUB_TODAY` trong `.env` / `.env.example` / `application.properties`.
- Mọi bài kiểm thử tự động (`backend/src/test`) phải chỉ định tường minh `tutorhub.today` (ví dụ `2026-12-23` qua constructor hoặc `@TestPropertySource`) để không phụ thuộc `.env` cục bộ.
- **Cách kiểm:**
  - `grep -rn "LocalDate\.now" tutorhub-sessions/backend/src/main` (PowerShell: `Select-String -Path (Get-ChildItem -Recurse tutorhub-sessions/backend/src/main -Filter *.java) -Pattern "LocalDate\.now"`) → kết quả trống.
  - `git diff tutorhub-sessions/.env.example tutorhub-sessions/backend/src/main/resources/application.properties` → kết quả trống.

## 4. Cấm hard-code dữ liệu mẫu
- Giảng viên chấm bài trên bộ dữ liệu khác bộ dữ liệu mẫu. **Cấm** hard-code `id` cụ thể, ngày mẫu (`2026-12-...`), khung giờ mẫu hay số tiền mẫu trong mã nguồn nghiệp vụ (`backend/src/main`).
- Ngoại lệ duy nhất được giữ nguyên từ starter-kit là giá trị mặc định của annotation `@Value("${tutorhub.today:2026-12-23}")` trong `SessionService`.
- **Cách kiểm:**
  - `grep -rnE "2026-12-|180000|200000|450000|460000" tutorhub-sessions/backend/src/main/java` → chỉ được phép xuất hiện duy nhất dòng `@Value("${tutorhub.today:2026-12-23}")` gốc trong `SessionService.java`.

## 5. Kiểu dữ liệu cho tiền, điểm và tỷ lệ
- Tiền tệ dùng số nguyên **`long`** (đơn vị VND) trong mọi phép tính, trường mới và phản hồi báo cáo/phí.
- Điểm thưởng dùng số nguyên **`int`** hoặc **`long`**.
- Tỷ lệ phần trăm làm tròn half-up dùng số nguyên (`long`/`int`, công thức `(cancelled * 200L + total) / (2L * total)`).
- **Cấm tuyệt đối** dùng `double`, `float`, `Double`, `Float` trong tính tiền, tính điểm và tính tỷ lệ.
- **Cách kiểm:**
  - `grep -rnE "\b(double|float|Double|Float)\b" tutorhub-sessions/backend/src/main/java/com/tutorhub/service` → kết quả trống.

## 6. Quy ước đặt tên mã nguồn và cơ sở dữ liệu
- Toàn bộ tên tệp, lớp, phương thức, biến, DTO, enum, bảng và cột mới phải viết bằng **tiếng Anh có nghĩa**: `PascalCase` cho lớp/enum, `camelCase` cho biến/hàm/JSON field, `snake_case` cho bảng và cột MySQL (ví dụ: `SessionExtension`, `session_extensions`, `actual_hours`, `extendSession`, `completeSession`, `getReportSummary`).
- **Cách kiểm:** Rà soát `git diff --name-only` và các lớp/cột mới thêm xác nhận 100% định danh bằng tiếng Anh có nghĩa, không dùng tên tiếng Việt không dấu hay tên viết tắt mơ hồ.

## 7. Định dạng lỗi thống nhất và thứ tự kiểm tra
- Mọi lỗi API trả về JSON thống nhất `{"error": "..."}` thông qua `ApiException` và `GlobalExceptionHandler`:
  - `400 Bad Request`: dữ liệu đầu vào sai định dạng, thiếu trường bắt buộc, sai kiểu dữ liệu hoặc ngoài miền giá trị hợp lệ.
  - `404 Not Found`: không tìm thấy tài nguyên (`session`, `student`, `tutor`).
  - `409 Conflict`: vi phạm trạng thái buổi học hoặc vi phạm quy tắc nghiệp vụ (ngày quá khứ/tương lai, quá 21:00, quá 2 lần thêm giờ, vượt hạn mức giờ/tuần, vượt trần 30% điểm, vượt điểm đang có).
- **Thứ tự kiểm tra bắt buộc:** `400 -> 404 -> 409`.
- Bổ sung `GlobalExceptionHandler` bắt `MethodArgumentTypeMismatchException`, `MissingServletRequestParameterException` (và các lỗi parse tham số đường dẫn/query) để luôn trả `400` với JSON `{"error": "..."}`, không rơi về phản hồi lỗi mặc định của Spring.
- **Cách kiểm:**
  - `curl -i "http://localhost:8080/api/sessions?studentId=abc"` → `HTTP/1.1 400` và body dạng `{"error":"..."}`.
  - `curl -i -X POST http://localhost:8080/api/sessions/abc/confirm` → `HTTP/1.1 400` và body dạng `{"error":"..."}`.

## 8. Quy ước trạng thái `CANCELLED`
- Buổi có trạng thái `CANCELLED` **không** tính vào bất kỳ kiểm tra nghiệp vụ nào (trùng ngày gia sư/học viên, tổng giờ trong tuần của học viên).
- Các buổi `PENDING`, `CONFIRMED`, `COMPLETED` **đều** được tính vào các kiểm tra trên.
- Riêng trong báo cáo tổng hợp (mục 4.3), chỉ đếm các buổi `COMPLETED` và `CANCELLED`, bỏ qua `PENDING` và `CONFIRMED`.
- **Cách kiểm:** Chạy `./gradlew test` với ca kiểm học viên có buổi `CANCELLED` trong tuần không bị tính vào hạn mức giờ tuần và báo cáo không đếm `PENDING`/`CONFIRMED` → tất cả test PASS.

## 9. Giao dịch cơ sở dữ liệu (`@Transactional`)
- Mọi thao tác ghi từ 2 bảng trở lên (hoặc nhiều bản ghi liên quan) **bắt buộc** đánh dấu `@Transactional` ở tầng `SessionService`:
  - Thêm giờ (`extendSession`): cập nhật bảng `sessions` + chèn bản ghi vào bảng `session_extensions`.
  - Hoàn thành buổi (`completeSession`): cập nhật bảng `sessions` + cập nhật `points` trong bảng `students`.
- **Cách kiểm:**
  - `grep -rn "@Transactional" tutorhub-sessions/backend/src/main/java/com/tutorhub/service` → hiển thị `@Transactional` gắn trên `extendSession` và `completeSession`.

## 10. Phương thức HTTP cho thao tác nghiệp vụ
- Các API xác nhận, thêm giờ và hoàn thành buổi đều dùng phương thức **`POST`**:
  - `POST /api/sessions/{id}/confirm`
  - `POST /api/sessions/{id}/extend`
  - `POST /api/sessions/{id}/complete`
- Vì `CorsConfig.java` đã cho phép `GET, POST, PUT, DELETE, OPTIONS`, **không cần sửa** `CorsConfig.java`.
- **Cách kiểm:**
  - `git diff tutorhub-sessions/backend/src/main/java/com/tutorhub/config/CorsConfig.java` → kết quả trống.
  - `grep -rn "@PostMapping" tutorhub-sessions/backend/src/main/java/com/tutorhub/controller/SessionController.java` → có đủ các đường dẫn tạo, xác nhận, thêm giờ, hoàn thành.

## 11. Giới hạn phạm vi sửa tệp
- Không sửa lan ngoài phạm vi yêu cầu; **tuyệt đối không sửa** `sample-agent.diff`, `tutorhub-sessions/database/init.sql`, `.env` hay giá trị `TUTORHUB_TODAY`.
- **Cách kiểm:**
  - `git diff --stat <commit đầu> HEAD` → chỉ xuất hiện các tệp thuộc `tutorhub-sessions/backend/src/`, `tutorhub-sessions/frontend/src/`, `docs/`, `AGENTS.md`, `submission.md`.
  - `git diff sample-agent.diff tutorhub-sessions/database/init.sql` → kết quả trống.

## 12. Tự động tái tạo bảng lịch sử và cột mới sau khi `init.sql` xoá DB
- **Cơ chế chọn:** Sử dụng JPA Entity kết hợp `spring.jpa.hibernate.ddl-auto=update` (đã bật sẵn trong `application.properties`):
  - Entity mới `SessionExtension` ánh xạ bảng `session_extensions` với khoá ngoại `session_id -> sessions(id)`.
  - Trường mới `actualHours` (kiểu `Integer`, `@Column(name = "actual_hours")`, nullable) trên entity `TutoringSession`.
- Vì không sửa `init.sql`, mỗi khi chạy lại `init.sql` (xoá và tạo lại `tutorhub_db`) rồi khởi động lại backend, Hibernate tự động tạo lại bảng `session_extensions` và cột `actual_hours` mà không làm hỏng dữ liệu mẫu.
- **Cách kiểm:** Dừng backend, nạp lại `init.sql` vào MySQL, khởi động lại backend, sau đó chạy SQL:
  - `USE tutorhub_db; SHOW TABLES;` → có đủ 4 bảng: `session_extensions`, `sessions`, `students`, `tutors`.
  - `USE tutorhub_db; DESCRIBE sessions;` → có cột `actual_hours` kiểu `int`, `Null = YES`.

## 13. Không commit tệp nhạy cảm và thư mục build
- Tuyệt đối không commit `.env`, `backend/build/`, `backend/.gradle/`, `frontend/node_modules/`.
- Trước mọi lệnh `git commit`, bắt buộc chạy `git status` để rà soát danh sách tệp thay đổi.
- **Cách kiểm:**
  - `git ls-files | grep -E "\.env$|build/|\.gradle/|node_modules/"` → kết quả trống.

## 14. Xác minh chạy thật trước khi commit
- Mỗi tính năng sau khi cài đặt phải:
  1. Chạy unit/integration test (`./gradlew test`) đạt 100% PASS.
  2. Khởi động backend và gọi kiểm thử thật bằng `curl` cho cả ca thành công lẫn ca lỗi (`400`, `404`, `409`).
  3. Khi có thay đổi frontend, chạy `npm run build` trong `tutorhub-sessions/frontend/` đạt mã thoát `0`.
- Không bao giờ chép lời tóm tắt của agent thay cho đầu ra chạy thật.
- **Cách kiểm:** Lưu lại đúng lệnh `curl`, `./gradlew test`, `npm run build` và kết quả thật của máy khi hoàn tất mỗi bước trước khi commit.

## 15. Quy ước Git và Commit
- Làm việc trực tiếp trên nhánh `main`; không tạo worktree, không tạo nhánh mới, không dùng `git push --force` hay `--force-with-lease`.
- Commit message viết bằng **tiếng Việt không dấu**, một dòng duy nhất, theo định dạng `<loai>: <viec da lam>` với `<loai>` là một trong `feat`, `fix`, `docs`, `chore`.
- **Cách kiểm:**
  - `git branch --show-current` → kết quả `main`.
  - `git log --oneline` → mọi commit đúng định dạng `<loai>: <viec da lam>` tiếng Việt không dấu.

## 16. Quy ước ngôn ngữ
- Mọi câu trả lời, báo cáo, tài liệu (`AGENTS.md`, `docs/SPEC.md`, `docs/PLAN.md`, `submission.md`) viết bằng **tiếng Việt có dấu**.
- Giữ tiếng Anh cho tên tệp, tên lớp, biến, hàm, bảng, cột, lệnh shell, đoạn mã và đầu ra thực tế.
- **Cách kiểm:** Kiểm tra trực tiếp các tệp tài liệu đảm bảo viết bằng tiếng Việt có dấu, rõ ràng; toàn bộ định danh trong `backend/src` và `frontend/src` dùng tiếng Anh.
