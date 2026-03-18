# Git 版本管理速查手册

## 项目信息
- **仓库地址**: https://github.com/yonghua-ye/spring-ai-policy-agent-demo
- **默认分支**: main
- **用户**: yonghua-ye <y19801200240@163.com>

---

## 📦 初始化 Git 仓库（新项目）

```bash
# 1. 初始化仓库
git init

# 2. 配置用户信息（首次使用）
git config --global user.name "yonghua-ye"
git config --global user.email "y19801200240@163.com"

# 3. 创建 .gitignore（排除不需要提交的文件）
# - node_modules/
# - target/
# - *.local.yml
# - .env

# 4. 添加所有文件
git add .

# 5. 提交
git commit -m "feat: 初始版本"

# 6. 关联远程仓库
git remote add origin https://github.com/yonghua-ye/你的仓库.git

# 7. 推送
git push -u origin main
```

---

## 🔄 日常开发流程

```bash
# 1. 查看修改状态
git status

# 2. 添加修改到暂存区
git add .                    # 所有文件
git add 文件名               # 单个文件

# 3. 提交
git commit -m "修改说明"

# 4. 推送到 GitHub
git push
```

---

## 🏷️ 版本标签

```bash
# 创建标签
git tag -a v1.0.0 -m "版本说明"

# 推送标签到远程
git push origin --tags

# 查看标签
git tag -l

# 切换到某个版本（只读）
git checkout v1.0.0

# 返回主分支
git checkout main
```

---

## ⚠️ 常见问题

### 推送失败 - 连接超时
```bash
# 配置代理（假设端口 7890）
git config --global http.proxy http://127.0.0.1:7890
git config --global https.proxy http://127.0.0.1:7890

# 取消代理
git config --global --unset http.proxy
git config --global --unset https.proxy
```

### 分支名称不匹配（master vs main）
```bash
# 推送到远程 main 分支
git push origin master:main

# 本地重命名
git branch -m master main

# 设置跟踪
git branch -u origin/main
```

### 强制推送（覆盖远程）
```bash
git push -f origin main
```

---

## 📊 常用命令速查

| 命令 | 作用 |
|------|------|
| `git status` | 查看文件状态 |
| `git log --oneline` | 查看提交历史 |
| `git diff` | 查看未提交的修改 |
| `git checkout -- 文件名` | 撤销某个文件的修改 |
| `git reset --hard HEAD` | 撤销所有未提交修改 |
| `git remote -v` | 查看远程仓库 |
| `git branch -a` | 查看所有分支 |

---

## 🔒 .gitignore 关键配置

```gitignore
# Java/Maven
target/
.mvn/wrapper/maven-wrapper.jar

# IDE
.idea/
.vscode/
*.iml

# Node.js
node_modules/
dist/

# 本地配置（含敏感信息）
**/application-local.yml
**/.env
```
