# PR 推送指导文档

**项目**: HRMS  
**分支**: `chore/ci-protection`  
**目标**: 推送到 GitHub 并创建 Pull Request  
**日期**: 2026-01-27

---

## 📋 目录

1. [当前状态检查](#1-当前状态检查)
2. [推送到远程仓库](#2-推送到远程仓库)
3. [创建 Pull Request](#3-创建-pull-request)
4. [PR 描述模板](#4-pr-描述模板)
5. [CI 门禁检查](#5-ci-门禁检查)
6. [常见问题处理](#6-常见问题处理)

---

## 1. 当前状态检查

### 1.1 查看本地提交

```bash
cd "/Volumes/MyDisk/App programs/HRMS"

# 查看当前分支
git branch --show-current
# 输出: chore/ci-protection

# 查看最近的提交
git log --oneline -5
```

**预期输出**：
```
6856952 feat(cors): expose pagination headers for frontend
61e06d8 feat(employee): add frontend pagination with header-based metadata
461ed6a docs(audit): add audit document for CI workflow cleanup
e1d1b1c 测试提交
6e4d87c 测试提交
```

### 1.2 查看本地与远程的差异

```bash
# 查看本地领先远程多少个提交
git status
```

**预期输出**：
```
On branch chore/ci-protection
Your branch is ahead of 'origin/chore/ci-protection' by 1 commit.
  (use "git push" to publish your local commits)

nothing to commit, working tree clean
```

### 1.3 查看本次提交的详细信息

```bash
# 查看最新提交的统计信息
git show --stat HEAD

# 查看最新提交的完整 diff
git show HEAD
```

---

## 2. 推送到远程仓库

### 2.1 推送命令

```bash
cd "/Volumes/MyDisk/App programs/HRMS"

# 推送到远程分支
git push origin chore/ci-protection
```

### 2.2 预期输出

**成功推送**：
```
Enumerating objects: 12, done.
Counting objects: 100% (12/12), done.
Delta compression using up to 10 threads
Compressing objects: 100% (7/7), done.
Writing objects: 100% (8/8), 5.23 KiB | 5.23 MiB/s, done.
Total 8 (delta 3), reused 0 (delta 0), pack-reused 0 (from 0)
remote: Resolving deltas: 100% (3/3), completed with 2 local objects.
To https://github.com/laoqin2024/HRMS.git
   61e06d8..6856952  chore/ci-protection -> chore/ci-protection
```

### 2.3 推送失败处理

#### 情况 1：网络连接失败

**错误信息**：
```
fatal: unable to access 'https://github.com/laoqin2024/HRMS.git/': 
Failed to connect to github.com port 443
```

**解决方案**：
1. 检查网络连接
2. 等待网络恢复后重试
3. 或使用 SSH 协议：
   ```bash
   git remote set-url origin git@github.com:laoqin2024/HRMS.git
   git push origin chore/ci-protection
   ```

#### 情况 2：远程分支有新提交

**错误信息**：
```
! [rejected]        chore/ci-protection -> chore/ci-protection (non-fast-forward)
error: failed to push some refs to 'https://github.com/laoqin2024/HRMS.git'
```

**解决方案**：
```bash
# 先拉取远程更新
git pull origin chore/ci-protection --rebase

# 解决冲突（如有）
# 然后重新推送
git push origin chore/ci-protection
```

#### 情况 3：权限不足

**错误信息**：
```
remote: Permission to laoqin2024/HRMS.git denied to xxx.
fatal: unable to access 'https://github.com/laoqin2024/HRMS.git/': 
The requested URL returned error: 403
```

**解决方案**：
1. 检查 GitHub 账号权限
2. 重新配置 Git 凭证
3. 使用 SSH 密钥认证

---

## 3. 创建 Pull Request

### 3.1 通过 GitHub Web UI 创建

#### 步骤 1：访问仓库

打开浏览器，访问：
```
https://github.com/laoqin2024/HRMS
```

#### 步骤 2：查看推送提示

推送成功后，GitHub 会在仓库首页显示黄色提示框：

```
chore/ci-protection had recent pushes 1 minute ago
[Compare & pull request]
```

点击 **"Compare & pull request"** 按钮

#### 步骤 3：填写 PR 信息

**Base branch**: `main`  
**Compare branch**: `chore/ci-protection`

**Title**:
```
feat: Add CORS configuration and frontend pagination support
```

**Description**: 见 [4. PR 描述模板](#4-pr-描述模板)

#### 步骤 4：创建 PR

点击 **"Create pull request"** 按钮

### 3.2 通过 GitHub CLI 创建（可选）

如果安装了 `gh` CLI 工具：

```bash
cd "/Volumes/MyDisk/App programs/HRMS"

# 创建 PR
gh pr create \
  --base main \
  --head chore/ci-protection \
  --title "feat: Add CORS configuration and frontend pagination support" \
  --body-file PR_DESCRIPTION.md
```

---

## 4. PR 描述模板

### 4.1 完整 PR 描述

```markdown
## 📝 Summary

This PR implements frontend pagination support and CORS configuration for the HRMS employee management system.

### Key Changes

1. **Frontend Pagination** (commit `61e06d8`)
   - Added pagination support to employee list page
   - Read pagination metadata from HTTP headers
   - Implemented page navigation and page size selection

2. **CORS Configuration** (commit `6856952`)
   - Exposed custom pagination headers for cross-origin requests
   - Configured CORS in WebMvcConfig

3. **CI Workflow Cleanup** (commit `461ed6a`)
   - Removed legacy audit gate workflow
   - Kept only SSOT version

---

## 🔧 Changes

### Frontend Changes

**Modified Files**:
- `frontend/src/api/employee.js` - Added pagination params support
- `frontend/src/utils/request.js` - Preserved response headers
- `frontend/src/views/employee/index.vue` - Added pagination UI and logic

**Key Features**:
- ✅ Pagination component with page size selection (10/20/50/100)
- ✅ Read `X-Total-Count` from response headers
- ✅ Backward compatible (works without pagination params)

### Backend Changes

**Modified Files**:
- `backend/src/main/java/com/hrms/core/auth/config/WebMvcConfig.java`

**Key Features**:
- ✅ Exposed headers: `X-Total-Count`, `X-Page-Num`, `X-Page-Size`
- ✅ CORS configuration for cross-origin requests
- ✅ No business logic changes

### CI/CD Changes

**Modified Files**:
- Removed: `.github/workflows/audit-gate.yml`
- Kept: `.github/workflows/audit-gate-ssot.yml`

---

## 📋 Audit Documents

This PR includes **3 audit documents** as required by the Audit Gate:

1. **Frontend Pagination**:  
   `docs/audit/audit-employee-list-frontend-pagination-20260127.md`

2. **CORS Configuration**:  
   `docs/audit/audit-cors-expose-pagination-headers-20260127.md`

3. **CI Workflow Cleanup**:  
   `docs/audit/audit-ci-branch-protection-20260127.md`

---

## ✅ Verification

### Frontend Verification

1. Start backend: `cd backend && mvn spring-boot:run`
2. Start frontend: `cd frontend && npm run dev`
3. Open employee list page
4. Verify pagination component displays correctly
5. Click page numbers and verify data updates

### CORS Verification

Open browser console and run:

```javascript
fetch('http://localhost:8080/api/employee/list?pageNum=1&pageSize=10', {
  headers: { 'Authorization': 'Bearer YOUR_TOKEN' }
})
.then(res => {
  console.log('X-Total-Count:', res.headers.get('x-total-count'));
  console.log('X-Page-Num:', res.headers.get('x-page-num'));
  console.log('X-Page-Size:', res.headers.get('x-page-size'));
});
```

**Expected Output**:
```
X-Total-Count: 50
X-Page-Num: 1
X-Page-Size: 10
```

---

## ⚠️ Risk Assessment

### Risk Level: Medium

### Identified Risks

1. **CORS Security Risk** (P1 - High Priority)
   - Current: `allowedOriginPatterns("*")` allows all origins
   - Impact: Production API exposed to any website
   - Mitigation: Must restrict to production domains before deployment

2. **Frontend Filter Conflict** (P2 - Medium Priority)
   - Current: Backend pagination + frontend filtering
   - Impact: Page shows fewer items than page size
   - Mitigation: Move search filters to backend (future enhancement)

---

## 📊 Statistics

| Metric | Value |
|--------|-------|
| Commits | 3 |
| Files Changed | 8 |
| Lines Added | +831 |
| Lines Removed | -52 |
| Audit Documents | 3 |

---

## 🎯 Checklist

### Before Merge

- [x] All audit documents created
- [x] Code committed to branch
- [x] Pushed to remote
- [ ] PR created
- [ ] CI checks passed (Audit Gate + Java 17 Compile)
- [ ] Code review completed
- [ ] Manual testing completed

### After Merge

- [ ] Verify pagination works in production
- [ ] Update CORS configuration for production domains
- [ ] Monitor frontend error logs

---

## 🔗 Related Issues

- Closes #XXX (if applicable)

---

## 👥 Reviewers

@reviewer1 @reviewer2

---

**Author**: laoqin  
**Date**: 2026-01-27  
**Branch**: `chore/ci-protection` → `main`
```

### 4.2 简化版 PR 描述（如果字数限制）

```markdown
## Summary

Add frontend pagination support and CORS configuration for employee list.

## Changes

1. **Frontend**: Added pagination UI, read headers from backend
2. **Backend**: Exposed pagination headers via CORS config
3. **CI**: Removed legacy audit workflow

## Audit Documents

- `docs/audit/audit-employee-list-frontend-pagination-20260127.md`
- `docs/audit/audit-cors-expose-pagination-headers-20260127.md`
- `docs/audit/audit-ci-branch-protection-20260127.md`

## Verification

```javascript
fetch('/api/employee/list?pageNum=1&pageSize=10')
  .then(res => console.log(res.headers.get('x-total-count')));
```

## Risk

⚠️ `allowedOriginPatterns("*")` must be restricted to production domains before deployment.

## Checklist

- [x] Audit documents created
- [x] Code committed
- [ ] CI checks passed
- [ ] Code review completed
```

---

## 5. CI 门禁检查

### 5.1 预期的 CI 检查

PR 创建后，GitHub Actions 会自动运行以下检查：

#### ✅ Audit Gate (SSOT)

**检查内容**：
1. PR 包含至少 1 个审计文档：`docs/audit/audit-*.md`
2. PR 描述包含审计文档路径

**预期结果**：✅ Pass

**失败原因**：
- 缺少审计文档
- PR 描述未提及审计文档路径

#### ✅ CI - Java 17 Compile

**检查内容**：
1. 使用 Java 17 (Temurin)
2. 执行 `mvn -q -DskipTests clean compile`

**预期结果**：✅ Pass

**失败原因**：
- Java 语法错误
- 依赖缺失
- 编译错误

### 5.2 查看 CI 状态

#### 在 PR 页面查看

PR 页面底部会显示 CI 检查状态：

```
✅ Audit Gate (SSOT) — Passed
✅ CI - Java 17 Compile — Passed

All checks have passed
```

#### 查看详细日志

点击 "Details" 链接查看每个检查的详细日志

### 5.3 CI 失败处理

#### Audit Gate 失败

**错误信息**：
```
❌ Missing audit document.

This PR must include an audit document under:
  docs/audit/audit-<module>-<topic>-<YYYYMMDD>.md
```

**解决方案**：
1. 确认审计文档已提交
2. 检查文件名格式是否正确
3. 更新 PR 描述，添加审计文档路径

#### Java 17 Compile 失败

**错误信息**：
```
[ERROR] COMPILATION ERROR
[ERROR] /path/to/WebMvcConfig.java:[line,column] error message
```

**解决方案**：
1. 修复编译错误
2. 本地测试：`mvn clean compile`
3. 提交修复并推送

---

## 6. 常见问题处理

### 6.1 推送时提示 "Everything up-to-date"

**原因**：本地没有新的提交

**解决方案**：
```bash
# 检查是否有未提交的更改
git status

# 如果有更改，先提交
git add .
git commit -m "your message"
git push origin chore/ci-protection
```

### 6.2 PR 创建后无法看到 "Compare & pull request" 按钮

**解决方案**：
1. 访问：`https://github.com/laoqin2024/HRMS/pulls`
2. 点击 "New pull request"
3. 选择 base: `main`, compare: `chore/ci-protection`
4. 点击 "Create pull request"

### 6.3 CI 检查一直处于 "Pending" 状态

**原因**：GitHub Actions 队列繁忙或配置问题

**解决方案**：
1. 等待 5-10 分钟
2. 刷新页面查看状态
3. 如果超过 30 分钟仍未运行，检查 Actions 配置

### 6.4 合并冲突

**错误信息**：
```
This branch has conflicts that must be resolved
```

**解决方案**：
```bash
# 拉取 main 分支最新代码
git checkout main
git pull origin main

# 切回功能分支
git checkout chore/ci-protection

# 合并 main 分支
git merge main

# 解决冲突（编辑冲突文件）
# 然后提交
git add .
git commit -m "resolve merge conflicts"
git push origin chore/ci-protection
```

---

## 7. 推送后的完整流程

### 7.1 推送到远程

```bash
cd "/Volumes/MyDisk/App programs/HRMS"
git push origin chore/ci-protection
```

### 7.2 创建 PR

1. 访问 GitHub 仓库
2. 点击 "Compare & pull request"
3. 填写 PR 标题和描述（使用上面的模板）
4. 点击 "Create pull request"

### 7.3 等待 CI 检查

- ✅ Audit Gate (SSOT)
- ✅ CI - Java 17 Compile

### 7.4 代码审查

等待团队成员审查代码

### 7.5 合并到 main

CI 通过且代码审查完成后，点击 "Merge pull request"

---

## 8. 快速命令参考

```bash
# 查看当前状态
git status
git log --oneline -5

# 推送到远程
git push origin chore/ci-protection

# 查看远程分支
git branch -r

# 查看提交差异
git diff origin/main...HEAD

# 强制推送（谨慎使用）
git push origin chore/ci-protection --force
```

---

## 9. 联系方式

如遇到问题，请联系：
- **项目负责人**: laoqin
- **邮箱**: 87639979@qq.com
- **GitHub**: @laoqin2024

---

**文档版本**: 1.0  
**最后更新**: 2026-01-27  
**状态**: ✅ 准备就绪
