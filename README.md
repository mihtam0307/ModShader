# SkyLite 0.10.0 – trời / sương / mây / nước / ánh sáng / màu cỏ / sao ban đêm + menu bật tắt (xem TOM-TAT-0.10.0.md)

Mục tiêu: **đẹp nhưng ít giảm FPS**.
Cách làm: ghi màu vào dữ liệu biome lúc load (Fabric Biome Modification API,
Environment Attributes của 1.21.11) + timeline ngày/đêm bằng data pack + ghi đè 4 shader vanilla (mây, sao).
Không Mixin, không thêm pass vẽ, không code chạy mỗi frame, chỉ dùng OpenGL (không cần Vulkan).

## Cách build

**GitHub tự build:** push lên GitHub → tab **Actions** → chạy mới nhất → mục **Artifacts** → tải `Artifacts`
(trong đó có `skylite-0.10.0.jar`; bỏ file `-sources.jar`).

**Build trên máy:** cần JDK 25, chạy `./gradlew build` → file mod ở `build/libs/skylite-0.10.0.jar`.

Bỏ jar + Fabric API vào thư mục mods.

## Cấu hình

`config/skylite.json` (tự tạo; file cũ tự được bổ sung mục mới):

```json
{
  "sky": true, "fog": true, "clouds": true,
  "water": true, "light": true, "biomeTint": true,
  "fogDistance": false, "cloudHeight": 0.0
}
```

- `water`: màu nước + sương/tầm nhìn dưới nước theo biome.
- `light`: pha màu ánh sáng trời (nhân với màu gốc, ban đêm vẫn tối).
- `biomeTint`: màu cỏ/lá cho rừng, rừng nhiệt đới, savanna.
- `fogDistance`: sương môi trường theo biome (đầm lầy, rừng tối, vườn nhợt, rừng nhiệt đới). **Mặc định tắt** - bật để thử.
- `cloudHeight`: 0 = vanilla. Thử 170-185 cho mây thấp, to hơn.

Nếu game lỗi/crash, tắt lần lượt `fogDistance`, `light`, `clouds` rồi gửi log.

## Giới hạn đã biết

- Biome được sửa lúc server/world load → hiệu lực khi chơi **một mình, LAN host,
  hoặc server có cài mod**. Vào server người khác (không có mod) sẽ không đổi màu.
- Chưa build/test được ở môi trường soạn code → có thể phải sửa theo log lỗi.
- Một số thuộc tính có thể bị timeline (giờ trong ngày) ghi đè; sẽ kiểm tra khi test.
- Biome hang động (deep dark, lush caves, dripstone caves) không bị đụng.

## Mới ở 0.4.0 (mây + sao ban đêm)

### Sửa lỗi sao ban đêm
v0.3 nhân độ sáng sao trong dữ liệu biome nhưng **không có tác dụng**: modifier của biome chạy trước timeline,
mà timeline ngày/đêm của vanilla dùng `maximum` nên ghi đè lại (0 × 1.6 = 0, sau đó max(…, 0.5) = 0.5).
Giờ sao làm bằng timeline riêng `data/skylite/timeline/night_sky.json`, gắn vào tag
`data/minecraft/tags/timeline/in_overworld.json` (cộng thêm, không ghi đè file vanilla):
- Độ sáng sao: đường cong vanilla x1.9, trần 0.95 (dùng `maximum` nên không phụ thuộc thứ tự timeline, ban ngày vẫn 0).
- Trời đêm xanh đậm thay vì đen (cộng `#060b24` vào màu trời, `#050916` vào màu sương). Muốn bỏ: xoá 2 mục
  `sky_color` / `fog_color` trong night_sky.json.
- Muốn sao sáng hơn/tối hơn: sửa hệ số trong `star_brightness` (file nằm trong jar, hoặc làm data pack riêng).

### Shader (pack dựng sẵn trong jar, mặc định BẬT)
(từ 0.10.0 shader tách thành các pack `skylite_sky`, `skylite_clouds`, `skylite_stars`, `skylite_water_m1..m7`; bật/tắt ở menu `/skylite`, xem TOM-TAT-0.10.0.md).
Ghi đè đúng 4 file vanilla 1.21.11 (đã kiểm tra tên + nội dung gốc, và biên dịch GLSL sạch):
- `rendertype_clouds.vsh/.fsh`: mây dày hơn (THICKNESS 1.5), mặt trên ấm, mặt hông/đáy ngả xanh (bóng đổ), hông tối dần
  xuống đáy, ban đêm có ánh trăng xanh nhẹ, mây xa hoà vào màu sương chân trời.
- `stars.vsh/.fsh`: mỗi ngôi sao có độ sáng + màu riêng (đa số mờ, ít sao sáng, rải trắng-xanh / vàng-cam).
- Chỉnh nhanh: `THICKNESS`, `MOON_TINT` ở đầu `rendertype_clouds.vsh`.
- Gói `extras/SkyLite-CloudShade-pack.zip` của v0.3 đã bị thay bằng pack này (đã bỏ khỏi extras).

### Config / menu
Bỏ `stars`, `starBrightness` (không còn ý nghĩa). File config cũ vẫn đọc bình thường.

### Menu: gõ `/skylite` trong game
- Bật/tắt: màu trời, sương, mây, nước, ánh sáng, màu cỏ/lá, sương xa.
- Độ cao mây (Gốc / 170 / 180 / 185), chế độ mây (Tắt → Phẳng → 3D, đổi ngay).
- Các mục màu / độ cao mây ghi vào dữ liệu biome nên **phải vào lại thế giới** mới thấy.
- Menu bị tràn trên màn hình nhỏ: giảm GUI Scale trong Video Settings.

### Chưa làm được (cần Mixin)
Sao nhấp nháy theo thời gian, sao to nhỏ khác nhau, mây nhận ánh sáng hoàng hôn theo hướng mặt trời:
shader mây/sao của 1.21.11 không có uniform thời gian hay hướng mặt trời, nên phải thêm Mixin mới làm được.

## Chưa build/test
Môi trường soạn code không có jar Minecraft nên chưa build thật. Tên chưa chắc, nếu build lỗi thì gửi log:
`ResourceLoader.registerBuiltinPack` (SkyLiteClient.java), `ColorModifier.MULTIPLY_RGB` (SkyLite.java),
và các lớp UI (`StringWidget`, `Button.builder`, `options.cloudStatus()`) trong SkyLiteScreen.java.

## Lấy mã nguồn Minecraft bằng GitHub Actions (để viết Mixin đúng tên)
File `.github/workflows/get-sources.yml` đã có sẵn trong gói này. Sau khi đẩy lên repo:
Actions → **Get Minecraft sources** → Run workflow → tải artifact `mc-sources` (gồm SkyRenderer.java,
CloudRenderer.java, build.gradle, gradle.properties) rồi gửi lại.
Workflow chỉ giải mã mã nguồn Minecraft, không biên dịch SkyLite.

## Nội dung gói
- `src/` – mã nguồn mod + data/timeline + shader pack dựng sẵn (chép vào template Fabric như hướng dẫn ở trên)
- `.github/workflows/get-sources.yml` – workflow lấy mã nguồn Minecraft
