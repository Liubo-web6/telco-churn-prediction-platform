# 证书目录（不提交到版本库，也已被 .dockerignore 排除在构建上下文之外）

HTTPS 部署（`docker compose -f docker-compose.https.yml up -d --build`）前，把证书按下面文件名放到本目录：

| 文件名 | 内容 |
|---|---|
| `fullchain.pem` | 服务器证书 + 中间证书链 |
| `privkey.pem` | 服务器私钥（无密码保护） |

获取方式（任选其一）：
1. 云厂商 / 学校提供的免费 SSL 证书（Nginx 版），下载后把 `.pem`/`.crt` 与 `.key` 改名放进来；
2. Let's Encrypt（certbot）：`certbot certonly --standalone -d 你的域名`，再拷贝 `/etc/letsencrypt/live/你的域名/` 下的两个文件；
3. 本地测试用自签名证书（Git Bash 自带 openssl），在 `deploy/nginx/certs/` 下执行：

```bash
openssl req -x509 -newkey rsa:2048 -nodes -days 365 \
  -keyout privkey.pem -out fullchain.pem \
  -subj "/CN=localhost" \
  -addext "subjectAltName=DNS:localhost,IP:127.0.0.1"
```

> 自签名证书浏览器会提示"不安全"，点"继续访问"即可，仅用于本地验证 HTTPS 配置。
> 使用 HTTPS 时记得同步修改 `deploy/nginx/https.conf` 中的 `server_name`。
