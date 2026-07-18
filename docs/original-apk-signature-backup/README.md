# 原 APK 公开签名证书备份

## 状态

**仅备份，当前复刻应用未读取、未发送、未接入任何请求。**

本目录保存原始 APK 中可公开提取的签名证书及 v1/JAR 签名块，供未来服务端增加“固定证书指纹或证书内容校验”时核对协议使用。

APK 中不包含原开发者私钥，因此本备份：

- 可以提供 X.509 证书 DER/PEM、Base64 DER 和证书指纹；
- 可以用于与服务端配置的公开证书或指纹进行相等性比对；
- 不能把复刻 APK 重新签成与原 APK 相同的签名；
- 不能完成需要原私钥对随机挑战进行签名的认证；
- 不应被误称为原签名私钥或原签名 keystore。

## 已确认的原始签名

真正的原外壳 APK 与独立业务 origin APK 使用同一张证书：

| 项目 | 原外壳 APK | 业务 origin APK |
|---|---|---|
| 原文件 | `E:\APPs\xiqu\com.liyuanxing.xiqu.apk` | `E:\APPs\xiqu\com.liyuanxing.xiqu_origin.apk` |
| APK SHA-256 | `0E9DF28CDEBEF5B9944D11FB3B177CFD785A12988591F8392F0B21C6781FDD30` | `79D71AF65091E65EFB1C516CFE3387E43B5B0EAE290B9679C3A74D8C9079C7C2` |
| 签名方案 | v1/v2/v3 | v1/v2/v3 |
| 证书 SHA-256 | `8A5238F28D851EB8592F262231AA6B72A51C38F1C4FB549AF138981A0D3C5B52` | 相同 |

证书属性：

| 属性 | 值 |
|---|---|
| Subject | `C=CN` |
| Issuer | `C=CN` |
| Serial | `65773ACB` |
| 有效期 | 2024-04-19 06:48:53 UTC 至 2049-04-13 06:48:53 UTC |
| SHA-256 | `8A5238F28D851EB8592F262231AA6B72A51C38F1C4FB549AF138981A0D3C5B52` |
| SHA-1 | `FE106E128F49C5EA720EF5D1EBE46D8366FE29A8` |
| MD5 | `6E47A92DA8C0B2D1ECAA66C50438E0F8` |
| 是否含私钥 | 否 |

中文名候选文件 `E:\APPs\xiqu\梨园行戏曲.apk` 使用 `CN=Android Debug` 证书，证书 SHA-256 为 `52FA8791A4420E506B1035AE60E5F7D458709971F9205DF75D1688A6B642A311`，不是本项目识别出的原始签名，因此没有把它作为原证书备份。

## 文件说明

| 文件 | 用途 |
|---|---|
| `original-apk-signer-x509.der` | 原签名 X.509 公钥证书的标准 DER；若未来协议要求证书原始字节或其 Base64，应以此为准。 |
| `original-apk-signer-x509.pem` | 同一证书的 PEM 表示，便于 OpenSSL、Java、服务端证书工具读取。 |
| `original-apk-signer-x509.base64` | DER 的无空格单行 Base64，便于未来固定字段请求。末尾只有换行。 |
| `outer-apk-v1-CERT.RSA` | 原外壳 APK 的 `META-INF/CERT.RSA` PKCS#7 签名块。 |
| `origin-apk-v1-CERT.RSA` | 原业务 APK 的 `META-INF/CERT.RSA` PKCS#7 签名块。 |
| `metadata.json` | 来源、证书属性、校验值和“未启用”状态的机器可读记录。 |

两个 `CERT.RSA` 文件不同是正常的：它们签署的 APK/JAR 内容不同；其中包含的 X.509 signer 证书已经比对为完全相同。

## 未来接入原则

1. 先让服务端运维明确校验的是证书 DER、Base64、SHA-256/SHA-1、包签名 API 返回值，还是需要私钥挑战。
2. 固定指纹/证书相等性校验可以从本目录取值；优先使用 SHA-256。
3. 如果服务端要求客户端用原私钥签名，本备份无法满足，必须取得原 keystore 或调整服务端信任当前复刻应用证书。
4. 接入前应新增明确的请求字段规格、测试环境验证和开关；不得在不清楚协议的情况下同时发送所有指纹。
5. 不要直接发送 `CERT.RSA` 签名块；通常服务端要的是 signer 证书或指纹，而不是与旧 APK 内容绑定的 PKCS#7 块。
6. 接入时必须更新 SPEC、数据契约、隐私/安全说明及回归测试。

## 独立校验示例

```powershell
$apksigner = 'D:\Android\Sdk\build-tools\<version>\apksigner.bat'
& $apksigner verify --verbose --print-certs `
    'E:\APPs\xiqu\com.liyuanxing.xiqu.apk'

Get-FileHash -Algorithm SHA256 `
    '.\docs\original-apk-signature-backup\original-apk-signer-x509.der'
```

DER 文件的 SHA-256 必须等于原 APK signer 证书 SHA-256：

```text
8A5238F28D851EB8592F262231AA6B72A51C38F1C4FB549AF138981A0D3C5B52
```
