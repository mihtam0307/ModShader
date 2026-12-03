# SkyLite 0.8.0 – Tóm tắt cập nhật

Mod Fabric 1.21.11, mục tiêu: đẹp như shader nhưng nhẹ, không giảm FPS. Chỉ dùng OpenGL (không cần Vulkan). Tham khảo ImmersiveVFX.
Bản này gồm phần mới (0.8.0) ở trên, 0.7.0 / 0.6.0 / 0.5.0 / 0.4.0 giữ nguyên ở dưới.

## Yêu cầu của bạn (0.8.0)
"Bóng phản chiếu dưới nước" làm cả 3 kiểu: (a) mặt nước phản chiếu địa hình/vật thể, (b) nhìn từ dưới nước lên thấy mặt nước như gương, (c) bóng/ánh sáng dưới nước.

## Kết quả từng kiểu
| Kiểu | Kết quả |
|---|---|
| (b) Nhìn lên mặt nước từ dưới | **LÀM ĐƯỢC.** Ngoài góc tới hạn (~48.6°) mặt nước là gương (phản xạ toàn phần, màu nước tối, gợn theo sóng, đục hẳn); trong góc là "cửa sổ" nhìn ra trời, sáng nhẹ. Mượt giữa hai vùng. |
| (c) Ánh sáng dưới nước | **LÀM ĐƯỢC một phần: ánh sáng nhảy (caustics)** trên đáy/vách khi đang ở dưới nước: vân sáng chuyển động, mạnh trên mặt nằm ngang, mờ dần theo khoảng cách và chỉ sáng ở chỗ có ánh trời. **Chưa làm: tia sáng xuyên nước (god rays) và bóng đổ**, vì cần pass hậu kỳ / bóng đổ. |
| (a) Phản chiếu địa hình/vật thể lên mặt nước | **CHƯA LÀM.** Cần vẽ lại cảnh (planar) hoặc SSR đọc depth/color buffer; shader terrain không có dữ liệu này, resource pack không thêm pass được. Cần Mixin + `mc-sources`, và tốn FPS (trái mục tiêu). Hiện mặt nước vẫn phản chiếu màu trời (0.6/0.7). |

## Cách làm
- Dùng chung một đoạn GLSL cho 2 đường: **không Sodium** (pack "SkyLite Water", ghi đè `terrain.vsh/.fsh` vanilla) và **Sodium** (`SodiumWaterPatch`). Cả hai sinh ra từ cùng mẫu nên khớp nhau.
- Biết camera đang ở dưới nước bằng uniform sương có sẵn: sương ngắn (<100), mật độ bắt đầu <1, màu sương xanh và tối. Không thêm uniform nào.
- Normal địa hình cho caustics tính từ đạo hàm vị trí (không cần attribute Normal), nên Sodium cũng dùng được.
- Thời gian + vị trí trong chunk gửi qua `v_SkyLocal` / `skyLocal`; số chu kỳ là số nguyên nên liền mạch giữa chunk và khi đồng hồ quay vòng.
- Không SSR, không texture, không thêm pass vẽ.

## Menu và mức đồ hoạ
- Thêm nút "Dưới nước (Sodium)" (`waterUnder`, cột phải hàng cuối). Cần "Nước lấp lánh" bật.
- Yếu / Vừa: tắt hiệu ứng dưới nước. Cao / Rất Cao: bật.
- Pack không Sodium không đọc được config: bật/tắt ở Resource Packs → "SkyLite Water" (gồm cả (b) và (c)).

## Chỉnh nhanh
| Muốn đổi | Sửa ở đâu |
|---|---|
| Bật/tắt dưới nước (Sodium) | nút trong `/skylite` hoặc `waterUnder` trong `config/skylite.json` |
| Độ mạnh gương/caustics | `shineStrength` (Sodium); hằng số `SH` trong `terrain.fsh` (không Sodium) |
| Góc tới hạn gương | `smoothstep(0.60, 0.72, slCos)` trong shader |
| Độ sáng caustics | số `0.9` ở dòng `color.rgb *= 1.0 + slCs * 0.9 ...` |
| Cách nhận ra đang dưới nước | dòng `bool slUnder = ...` trong shader |

## Đã kiểm tra
- Shader không Sodium: ghép `#moj_import`, glslangValidator sạch (vertex, fragment, có/không `ALPHA_CUTOUT`), link sạch.
- Shader Sodium: patch Java chạy thật lên `block_layer_opaque.vsh/.fsh` của Sodium 0.8.14, 8 tổ hợp (sóng 1/3, lấp lánh 1/2, dưới nước bật/tắt) × có/không `USE_FOG` × có/không `USE_FRAGMENT_DISCARD`: vertex, fragment và link đều sạch; chạy lần hai không bị nhân đôi; shader lạ giữ nguyên.
- Có chạy một lỗi cố ý để chắc validator bắt được lỗi.
- `SodiumWaterPatch.java` biên dịch được bằng JDK 21; logic mức đồ hoạ chạy đúng (mức nào cũng nhận lại đúng mức đó, sửa 1 mục thì thành Tuỳ chỉnh, mặc định cũ = Cao).
- Các file JSON hợp lệ; ngoặc Java cân bằng.

## Danh sách file
**Sửa:**
- `SodiumWaterPatch.java` (viết lại phần GLSL: mặt nước dưới/trên, caustics; `patchFragment` thêm tham số `underwaterFx`)
- `mixin/SodiumShaderParserMixin.java` (truyền `cfg.waterUnder`)
- `SkyLiteConfig.java` (`waterUnder`, thêm vào các mức)
- `SkyLiteScreen.java` (nút "Dưới nước")
- `resourcepacks/skylite_water/.../terrain.vsh`, `terrain.fsh` (thêm gương dưới nước + caustics)
- `lang/vi_vn.json`, `lang/en_us.json`, `fabric.mod.json` (0.8.0)

**Đổi tên:** `TOM-TAT-0.7.0.md` → `TOM-TAT-0.8.0.md` (file này).

## Chưa làm
- (a) Phản chiếu địa hình/vật thể lên mặt nước (SSR/planar). Tia sáng xuyên nước (god rays) và bóng đổ dưới nước.
- Bloom, SSAO, TAA, bóng đổ động, vignette/sharpen.
- Mây/bầu trời giống ImmersiveVFX: cần Mixin + `mc-sources` (chạy `get-sources.yml`, gửi artifact `mc-sources`).

## Lưu ý
- **Chưa build mod và chưa chạy thử trong game.** Shader và phần Java thuần đã kiểm tra như trên, còn phần gọi API Minecraft (`GlassButton`, `SkyLiteScreen`, đăng ký pack) vẫn chưa biên dịch được ở đây. Nếu build lỗi, gửi log.
- **Chưa kiểm chứng trong game:** cách nhận ra "đang dưới nước" dựa vào uniform sương, có thể sai ở vài biome (nước màu sáng) hoặc bật nhầm trong tuyết bột. Nếu caustics hiện ở trên cạn hoặc không hiện dưới nước thì báo mình để chỉnh điều kiện.
- Số liệu nhìn (độ sáng caustics, độ tối gương, độ rộng cửa sổ) chọn theo tính toán, chưa chỉnh bằng mắt.
- Vị trí caustics lặp lại mỗi 16 khối (tính theo toạ độ trong chunk); đã chọn số sóng nguyên để không lộ đường nối.
- Nếu nước hỏng/đen: tắt "SkyLite Water" (không Sodium) hoặc tắt nút "Dưới nước" / "Nước lấp lánh" (Sodium), rồi gửi `latest.log`.

---

# Bản 0.7.0 (giữ nguyên bên dưới)

Mod Fabric 1.21.11, mục tiêu: đẹp như shader nhưng nhẹ, không giảm FPS. Chỉ dùng OpenGL (không cần Vulkan). Tham khảo ImmersiveVFX.
Bản này gồm phần mới (0.7.0) ở trên, 0.6.0 / 0.5.0 / 0.4.0 giữ nguyên ở dưới.

## Yêu cầu của bạn (0.7.0)
- Sóng + lấp lánh nước khi không dùng Sodium, và không dùng Sodium vẫn chạy OK.
- Menu bật/tắt tính năng, có mức định sẵn Yếu / Vừa / Cao / Rất Cao, giao diện Glass.
- Chưa làm (liệt kê ở mục "Chưa làm"): bóng phản chiếu dưới nước, bloom, SSR, SSAO, TAA, bóng đổ động, vignette/sharpen, mây/trời giống ImmersiveVFX.

## 1) Sóng + lấp lánh nước khi KHÔNG dùng Sodium (mới)
- Nguyên nhân chưa có: 0.5/0.6 chỉ patch shader của Sodium; vanilla dùng `terrain.vsh/.fsh` riêng.
- Cách làm: resource pack dựng sẵn mới **"SkyLite Water"** (mặc định bật) ghi đè đúng 2 file `shaders/core/terrain.vsh` và `terrain.fsh` của 1.21.11.
- Lấy file gốc 1.21.11 thật (misode/mcmeta, tag `1.21.11-assets`), chỉ chèn thêm, giữ nguyên phần còn lại.
- Cùng thuật toán với bản Sodium: 3 sóng sin ở đỉnh, normal sóng, Fresnel, bóng sáng/tối, lấp lánh. Nhận ra nước bằng cao độ k/9 khối + màu đỉnh xanh > đỏ.
- Thời gian lấy từ `GameTime` (1 vòng = 24000 tick = 1200 giây; số chu kỳ / 60 giây là số nguyên nên liền mạch).
- Có Sodium thì game không dùng shader này (Sodium có shader riêng) nên không xung đột.
- Tắt/bật: Options → Resource Packs → "SkyLite Water". Độ mạnh cố định mức mặc định (pack không đọc được config).

## 2) Mức đồ hoạ định sẵn (mới)
| Mức | Nội dung |
|---|---|
| Yếu | chỉ màu trời/sương/mây/nước; tắt ánh sáng, màu cỏ/lá, sóng, lấp lánh |
| Vừa | + ánh sáng, màu cỏ/lá, sóng nước nhẹ (0.7) |
| Cao | + sóng 1.0 + lấp lánh 1.0 (giống mặc định cũ) |
| Rất Cao | sóng 1.5 + lấp lánh 1.5 |
- Mức chỉ đổi các tính năng ĐANG CÓ (chưa có bloom/SSR... nên chưa nằm trong mức). Độ cao mây và mây 3D giữ nguyên.
- Tự nhận mức đang dùng; chỉnh tay khác mức nào thì không nút nào sáng (Tuỳ chỉnh).
- Các mức chỉ đổi Sodium + màu biome. "SkyLite Water" (không Sodium) tắt/bật riêng ở Resource Packs.

## 3) Menu kiểu Glass (mới)
- Nền: làm mờ có sẵn của game + khung kính trong mờ, viền sáng, vạch sáng cạnh trên.
- Nút `GlassButton`: nền trong, sáng lên khi trỏ chuột, mức đang chọn viền xanh nhạt.
- Hàng mức Yếu/Vừa/Cao/Rất Cao nằm trên cùng, hai cột bật/tắt bên dưới.

## Chỉnh nhanh
| Muốn đổi | Sửa ở đâu |
|---|---|
| Nội dung từng mức | `applyPreset` trong `SkyLiteConfig.java` |
| Màu/độ trong của nút, khung kính | `GlassButton.java`, `renderBackground` trong `SkyLiteScreen.java` |
| Độ mạnh sóng/lấp lánh không Sodium | hằng số trong `skylite_water/.../terrain.vsh` (0.040/0.030/0.018) và `SH` trong `terrain.fsh` |

## Đã kiểm tra
- `terrain.vsh/.fsh` mới: ghép `#moj_import`, glslangValidator sạch cả hai file, có và không có `ALPHA_CUTOUT`, link vertex + fragment sạch.
- Các file JSON hợp lệ; ngoặc trong file Java cân bằng.
- Logic mức định sẵn đọc lại bằng tay (mặc định cũ = Cao; sửa 1 mục thì thành Tuỳ chỉnh).

## Danh sách file
**Mới:**
- `resourcepacks/skylite_water/pack.mcmeta`
- `resourcepacks/skylite_water/assets/minecraft/shaders/core/terrain.vsh`
- `resourcepacks/skylite_water/assets/minecraft/shaders/core/terrain.fsh`
- `GlassButton.java`

**Sửa:** `SkyLiteScreen.java` (viết lại: Glass + hàng mức), `SkyLiteConfig.java` (`applyPreset`, `detectPreset`), `SkyLiteClient.java` (đăng ký pack "SkyLite Water"), `lang/vi_vn.json`, `lang/en_us.json`, `fabric.mod.json` (0.7.0)

**Đổi tên:** `TOM-TAT-0.6.0.md` → `TOM-TAT-0.7.0.md` (file này).

## Chưa làm
- Bóng phản chiếu dưới nước: chưa rõ bạn muốn kiểu nào (xem câu hỏi cuối).
- Bloom, SSR, SSAO, TAA, bóng đổ động, vignette/sharpen: cần pass hậu kỳ hoặc pass bóng, mà Sodium/vanilla 1.21.11 không cho thêm bằng resource pack; cần Mixin + `mc-sources`, và đi ngược mục tiêu "không giảm FPS".
- Mây/bầu trời giống ImmersiveVFX: cần Mixin + `mc-sources` (chạy `get-sources.yml`, gửi artifact `mc-sources`).

## Lưu ý
- **Chưa build và chưa chạy thử trong game** (môi trường này không có JDK / Minecraft). Nếu build lỗi, gửi log.
- Phần dễ lỗi tên nhất: `GlassButton.renderWidget` (có thể bị đổi chữ ký ở 1.21.11), `g.renderOutline/fillGradient/drawCenteredString`, `rebuildWidgets()`, `Button.DEFAULT_NARRATION`.
- Chưa kiểm chứng trong game: `GameTime` đúng là tick/24000 (nếu sóng đứng yên hoặc giật thì báo mình), độ sáng/độ mạnh nước chọn theo tính toán.
- Nếu vào game bị đen/hỏng nước: tắt "SkyLite Water" rồi gửi `latest.log`.

---

# Bản 0.6.0 (giữ nguyên bên dưới)

Mod Fabric 1.21.11, mục tiêu: đẹp như shader nhưng nhẹ, không giảm FPS. Chỉ dùng OpenGL (không cần Vulkan). Tham khảo ImmersiveVFX.
Bản này gồm phần mới (0.6.0) ở trên, 0.5.0 và 0.4.0 giữ nguyên ở dưới.

## Yêu cầu của bạn (0.6.0)
- Kiểm tra lại mây và bầu trời so với ImmersiveVFX.
- Đổi mặt nước sóng sánh như các shader đã gửi (LIGHT, MakeUp/E-LITE, Mellow).
- Tham khảo các shader để cải tiến hiệu ứng cho cả mod.

## 1) Kiểm tra mây + bầu trời so với ImmersiveVFX (kết luận: CHƯA giống, đã làm được một phần)
ImmersiveVFX làm bằng Mixin, mỗi frame tính:
- Màu trời theo biome × 15 mốc giờ (đỉnh trời, chân trời, mây gần, mây xa), có bảng LUT.
- Hướng mặt trời, mưa, độ che nắng của mây, rồi tonemap.
- Mây: màu = pha giữa ánh sáng mặt trời và ánh sáng nền, đổi theo giờ/mưa, xa dần hoà vào màu trời.

SkyLite hiện chỉ ghi đè shader mây/sao của vanilla, shader đó không có hướng mặt trời, giờ trong ngày hay mưa, nên:
- Không làm được: mây nhận ánh sáng theo hướng mặt trời, tonemap, LUT trời theo biome.
- Làm được bằng data (không Mixin): màu theo giờ. Đã thêm timeline `skylite:sky_glow`:
  - Hoàng hôn (tick ~12000-14000) và bình minh (~22000-500): mây ngả cam → hồng → tím, sương chân trời ấm, đỉnh trời ngả tím nhẹ.
  - Dùng `multiply` đúng định dạng vanilla đang dùng (`cloud_color` dạng `#AARRGGBB`, `sky_color`/`fog_color` dạng `#RRGGBB`), nên không ghi đè timeline vanilla.
- Muốn giống hẳn ImmersiveVFX: cần Mixin. Việc cần từ bạn: chạy workflow `get-sources.yml` (Actions → Get Minecraft sources) và gửi artifact `mc-sources`.
- ImmersiveVFX nhắm Minecraft 26.3, giấy phép All Rights Reserved: chỉ tham khảo cách làm, bảng màu và code tự viết.

## 2) Mặt nước sóng sánh (Sodium)
Vertex (đã có từ 0.5.0, giữ nguyên): 3 sóng sin dịch đỉnh nước theo trục Y.
Mới ở 0.6.0, thêm vào fragment shader của Sodium (theo cách rẻ của LIGHT/Mellow/MakeUp, không SSR, không thêm pass vẽ):
- Normal sóng từ 4 sóng sin (thay cho texture normal của Mellow).
- Fresnel: nhìn xiên nước phản chiếu "trời" (màu lấy từ `u_FogColor`, thêm sắc xanh hơn khi phản chiếu lên cao), nhìn thẳng thì trong như cũ; nước đục dần ở góc xiên.
- Bóng sáng/tối theo độ dốc sóng.
- Lấp lánh (glint) mờ dần theo khoảng cách, chỉ sáng ngoài trời.
- Nút bật/tắt "Nước lấp lánh (Sodium)" trong `/skylite`; cần "Sóng nước" đang bật.
- Khác 3 shader: không có phản chiếu địa hình (SSR) và không có chói theo hướng mặt trời, vì Sodium không truyền hướng mặt trời vào shader terrain.

## Chỉnh nhanh
| Muốn đổi | Sửa ở đâu |
|---|---|
| Bật/tắt sóng | nút trong `/skylite` hoặc `waterWaves` trong `config/skylite.json` |
| Bật/tắt lấp lánh | nút trong `/skylite` hoặc `waterShine` |
| Độ cao sóng | `waveStrength` (1.0 mặc định, tối đa 3) |
| Độ mạnh lấp lánh / độ nghiêng normal | `shineStrength` (1.0 mặc định, 0.5 nhẹ, 2.0 mạnh) |
| Màu mây/trời/sương lúc hoàng hôn, bình minh | `data/skylite/timeline/sky_glow.json` (muốn bỏ: xoá `skylite:sky_glow` khỏi `data/minecraft/tags/timeline/in_overworld.json`) |

Đổi cài đặt xong nên khởi động lại game để áp dụng.

## Đã kiểm tra
- Lấy `block_layer_opaque.vsh/.fsh` thật của Sodium 0.8.14 (tag `mc1.21.11-0.8.14` trên GitHub), chạy patch: cả hai chèn đúng mốc, chạy hai lần không bị nhân đôi, shader lạ thì giữ nguyên.
- Ghép include, kiểm tra bằng glslangValidator: vertex sạch, fragment sạch, link vertex + fragment sạch (có và không có `USE_FOG`, thông số tối thiểu và tối đa). Có chạy thử một lỗi cố ý để chắc công cụ bắt được lỗi.
- Các file JSON hợp lệ; tick của timeline mới tăng dần trong [0, 24000).

## Danh sách file
**Sửa:**
- `SodiumWaterPatch.java` (thêm `patchFragment`, `isTerrainFragment`, vertex gửi `v_SkyWater` / `v_SkyView`)
- `mixin/SodiumShaderParserMixin.java` (patch cả fragment)
- `SkyLiteConfig.java` (thêm `waterShine`, `shineStrength`)
- `SkyLiteScreen.java` (thêm nút lấp lánh)
- `lang/vi_vn.json`, `lang/en_us.json`
- `data/minecraft/tags/timeline/in_overworld.json` (thêm `skylite:sky_glow`)
- `fabric.mod.json` (version 0.6.0)

**Mới:** `data/skylite/timeline/sky_glow.json`

**Đổi tên:** `TOM-TAT-0.5.0.md` → `TOM-TAT-0.6.0.md` (file này).

## Chưa làm
- Mây/bầu trời giống ImmersiveVFX (cần Mixin + `mc-sources`, xem mục 1).
- Bloom, phản chiếu SSR, SSAO, TAA, bóng đổ động, vignette/sharpen của các shader: đều cần pass hậu kỳ hoặc pass bóng, đi ngược mục tiêu "nhẹ, không giảm FPS". Muốn thử bản nhẹ (ví dụ chỉ vignette) thì báo mình.
- Sóng + lấp lánh nước khi không dùng Sodium (shader terrain vanilla).

## Lưu ý
- **Chưa build và chưa chạy thử trong game.** Nếu build lỗi, gửi log.
- Số liệu nhìn (độ nghiêng sóng 0.07, mức Fresnel, độ sáng glint) chọn theo tính toán, chưa chỉnh bằng mắt trong game: nếu nước quá chói/quá tối thì giảm `shineStrength`.
- Fragment dùng biến do vertex gửi sang, nên hai phần luôn patch cùng nhau (tắt `waterWaves` thì tắt luôn lấp lánh). Tên Mixin chỉ đúng cho Sodium 0.8.14.
- Màu timeline hoàng hôn/bình minh chưa xem trong game; thứ tự áp dụng giữa các timeline không ảnh hưởng vì đều là `multiply`.

---

# Bản 0.5.0 (giữ nguyên bên dưới)

Mod Fabric 1.21.11, mục tiêu: đẹp như shader nhưng nhẹ, không giảm FPS. Chỉ dùng OpenGL (không cần Vulkan). Tham khảo ImmersiveVFX.
Bản này gồm phần mới (0.5.0) ở trên và toàn bộ tóm tắt 0.4.0 giữ nguyên ở dưới.

## Yêu cầu của bạn (0.5.0)
- Đổi mặt nước thành sóng sánh như các shader đã gửi (LIGHT, MakeUp/E-LITE, Mellow).
- Mod chạy cùng Sodium, cho phép dùng Mixin.
- Mây và bầu trời giống ImmersiveVFX: **đã so sánh, chưa làm** (xem mục "Chưa làm").

## Nguyên nhân / ràng buộc kỹ thuật
- Sodium đọc shader từ trong jar của nó (`/assets/sodium/shaders/...`), không qua resource pack, nên resource pack **không ghi đè được** shader terrain của Sodium.
- Shader terrain của Sodium không có cờ "đây là nước", và dùng chung một file cho mọi lớp block.
- LIGHT Shaders làm sóng bằng 2 sóng sin ở đỉnh (rẻ). MakeUp/E-LITE/Mellow dùng normal sóng + phản chiếu SSR (nặng, không hợp mục tiêu nhẹ). Skylite chọn cách của LIGHT.

## Chức năng đã thêm: sóng nước cho Sodium
- Mixin vào `ShaderParser.parseShader` của Sodium 0.8.14, chèn đoạn GLSL vào `block_layer_opaque.vsh` lúc Sodium nạp shader. Chỉ bật khi có Sodium.
- Nhận ra nước: cao độ đỉnh lẻ đúng k/9 khối (nước nguồn 8/9, nước chảy 7/9…1/9) và màu đỉnh có xanh dương/xanh lá lớn hơn đỏ. Dung nham (màu trắng) không bị rung.
- Sóng: 3 sóng sin dịch đỉnh nước theo trục Y, cộng bóng sáng/tối nhẹ theo độ dốc sóng. Không thêm pass vẽ, không SSR.
- Liền mạch giữa các chunk (số sóng trên 16 khối là số nguyên) và khi `u_CurrentTime` quay vòng (số chu kỳ trên 60 giây là số nguyên).
- Nếu Sodium đổi shader (không tìm thấy mốc để chèn) thì không sửa gì, game chạy như bình thường.
- Nút bật/tắt "Sóng nước (Sodium)" trong menu `/skylite` (cột phải).

## Chỉnh nhanh
| Muốn đổi | Sửa ở đâu |
|---|---|
| Bật/tắt sóng nước | nút trong `/skylite` hoặc `waterWaves` trong `config/skylite.json` |
| Độ cao sóng | `waveStrength` trong `config/skylite.json` (1.0 mặc định, 0.5 nhẹ, 2.0 mạnh, tối đa 3) |
| Hình dạng/tốc độ sóng | các hằng số trong `SodiumWaterPatch.java` (biên độ 0.040 / 0.030 / 0.018, vận tốc 36 / 27 / 45 chu kỳ mỗi 60 giây) |

Đổi cài đặt xong nên khởi động lại game để áp dụng.

## Đã kiểm tra
- Chạy thử patch trên `block_layer_opaque.vsh` thật của Sodium 0.8.14: chèn đúng mốc, chạy hai lần không bị nhân đôi, shader lạ thì giữ nguyên.
- Shader sau khi chèn qua glslangValidator sạch (cả khi bật và tắt fog).
- Các file JSON hợp lệ.

## Danh sách file
**Mới:**
- `src/main/java/com/skylite/SodiumWaterPatch.java`
- `src/main/java/com/skylite/mixin/SodiumShaderParserMixin.java`
- `src/main/java/com/skylite/mixin/SkyLiteMixinPlugin.java`
- `src/main/resources/skylite.mixins.json`
- `.github/workflows/get-sources.yml` (bản mới: lấy thêm `LiquidBlockRenderer`, `FluidRenderer` và toàn bộ shader gốc của Minecraft)

**Sửa:**
- `SkyLiteConfig.java` (thêm `waterWaves`, `waveStrength`)
- `SkyLiteScreen.java` (thêm nút sóng nước)
- `SkyLite.java` (chỉ sửa chú thích)
- `fabric.mod.json` (thêm `mixins`, `suggests` Sodium; số phiên bản vẫn ghi 0.4.0, chưa tăng)
- `lang/vi_vn.json`, `lang/en_us.json`

**Đổi tên:** `TOM-TAT-0.4.0.md` → `TOM-TAT-0.5.0.md` (file này).

## Chưa làm
- Mây và bầu trời giống ImmersiveVFX. ImmersiveVFX tính trời/mây bằng Mixin với bảng màu theo biome × 15 mốc giờ (đỉnh trời, chân trời, mây gần, mây xa), hướng mặt trời, mưa và tonemap. Skylite hiện chỉ ghi đè shader mây/sao vanilla nên không giống hoàn toàn được. Cần artifact `mc-sources` (chạy `get-sources.yml` mới) để viết Mixin đúng tên 1.21.11.
- ImmersiveVFX bạn gửi nhắm Minecraft 26.3, giấy phép All Rights Reserved: chỉ tham khảo cách làm, code và bảng màu sẽ tự viết.
- Sóng nước khi không dùng Sodium (shader terrain vanilla): chưa làm.

## Lưu ý
- **Chưa build và chưa chạy thử trong game.** Nếu build lỗi, gửi log.
- Tên Mixin chỉ đúng cho Sodium 0.8.14. Phần chưa chắc: tốc độ sóng (suy ra `u_CurrentTime` là mili giây vì Sodium gán từ `System.currentTimeMillis`).
- Nước dùng biome tint lạ (xanh không lớn hơn đỏ ít nhất 0.06) sẽ không có sóng.

---

# Bản 0.4.0 (giữ nguyên bên dưới)

Mod Fabric 1.21.11, mục tiêu: đẹp như shader nhưng nhẹ, không giảm FPS. Chỉ dùng OpenGL (không cần Vulkan). Tham khảo ImmersiveVFX.

## Yêu cầu của bạn
- Cải thiện thêm bản mod.
- Hoàn thiện **mây** và **sao ban đêm**.

## Lỗi đã fix
**Sao ban đêm không có tác dụng (v0.3)**
- Nguyên nhân: modifier của biome chạy trước timeline ngày/đêm. Timeline vanilla dùng `maximum` nên ghi đè lại (0 × 1.6 = 0, sau đó max(…, 0.5) = 0.5).
- Cách sửa: làm bằng timeline riêng, không dùng modifier của biome nữa.

## Chức năng đã cập nhật

### 1. Sao ban đêm
- Độ sáng sao = đường cong vanilla × 1.9, trần 0.95. Dùng `maximum` nên không phụ thuộc thứ tự timeline, ban ngày vẫn bằng 0.
- Trời đêm xanh đậm thay vì đen (cộng `#060b24` vào màu trời, `#050916` vào màu sương).
- Mỗi ngôi sao có độ sáng và màu riêng: đa số mờ, ít sao sáng, rải trắng-xanh và vàng-cam.

### 2. Mây
- Mây dày hơn (`THICKNESS` = 1.5).
- Mặt trên ấm, mặt hông và đáy ngả xanh như bóng đổ.
- Mặt hông tối dần xuống đáy khối mây.
- Ban đêm có ánh trăng xanh nhẹ lên mây.
- Mây xa hoà vào màu sương chân trời (không chỉ mờ dần).

### 3. Shader pack dựng sẵn trong jar
- Tên pack: "SkyLite Shaders", mặc định **bật**.
- Tắt/bật: Options → Resource Packs.
- Ghi đè đúng 4 file vanilla 1.21.11: `rendertype_clouds.vsh/.fsh`, `stars.vsh/.fsh`.
- Đã kiểm tra tên và nội dung gốc, biên dịch GLSL sạch.
- Không Mixin, không thêm pass vẽ.

### 4. Config và menu (`/skylite`)
- Bỏ `stars` và `starBrightness` (không còn ý nghĩa). Config cũ vẫn đọc bình thường.
- Menu còn: màu trời, sương, mây, nước, ánh sáng, màu cỏ/lá, sương xa, độ cao mây, chế độ mây (Tắt/Phẳng/3D).

## Chỉnh nhanh
| Muốn đổi | Sửa ở đâu |
|---|---|
| Độ dày mây | `THICKNESS` đầu `rendertype_clouds.vsh` |
| Ánh trăng trên mây | `MOON_TINT` đầu `rendertype_clouds.vsh` |
| Độ sáng sao | các giá trị trong `star_brightness`, `night_sky.json` |
| Bỏ trời đêm xanh | xoá mục `sky_color` và `fog_color` trong `night_sky.json` |

## Danh sách file
**Sửa:** `SkyLite.java`, `SkyLiteConfig.java`, `SkyLiteClient.java`, `SkyLiteScreen.java`, `lang/vi_vn.json`, `lang/en_us.json`, `fabric.mod.json` (0.4.0), `README.md`

**Mới:**
- `data/skylite/timeline/night_sky.json`
- `data/minecraft/tags/timeline/in_overworld.json`
- `resourcepacks/skylite_shaders/` (`pack.mcmeta`, 4 file shader)

**Bỏ:** `extras/SkyLite-CloudShade-pack.zip` (đã được pack mới thay thế)

## Chưa làm được (cần Mixin)
- Sao nhấp nháy theo thời gian, sao to nhỏ khác nhau.
- Mây nhận ánh sáng hoàng hôn theo hướng mặt trời.
- Lý do: shader mây/sao của 1.21.11 không có biến thời gian hay hướng mặt trời.

## Lưu ý
- **Chưa build và chưa chạy thử trong game.** Nếu build lỗi, gửi log.
- Phần dễ lỗi tên nhất: `ResourceLoader.registerBuiltinPack` (SkyLiteClient.java), `ColorModifier.MULTIPLY_RGB` (SkyLite.java), các lớp UI trong SkyLiteScreen.java.
- Nếu vào game bị đen màn hình: tắt "SkyLite Shaders" rồi gửi `latest.log`.
- Muốn làm Mixin: chạy workflow `get-sources.yml` rồi gửi lại artifact `mc-sources`.
