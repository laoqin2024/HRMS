# PR 创建指南

## 当前状态

### 分支信息
- **当前分支**: `chore/ci-protection`
- **目标分支**: `main`
- **最新提交**: 461ed6a (docs(audit): add audit document for CI workflow cleanup)

### 提交历史
```
461ed6a docs(audit): add audit document for CI workflow cleanup
e1d1b1c 测试提交
6e4d87c 测试提交
d9b41db chore(ci):remove legacy audit gate workflow
```

### 变更内容
1. 删除旧版审计门禁: `.github/workflows/audit-gate.yml`
2. 添加审计文档: `docs/audit/audit-ci-branch-protection-20260127.md`
3. 其他测试提交

---

## 待执行操作

### 1. 推送到远程（网络恢复后）

```bash
cd "/Volumes/MyDisk/App programs/HRMS"
git push origin chore/ci-protection
```

### 2. 创建 Pull Request

#### 方式 1：通过 GitHub Web UI

1. 访问: https://github.com/laoqin2024/HRMS
2. 点击 "Compare & pull request" 按钮
3. 填写 PR 信息（见下方模板）
4. 点击 "Create pull request"

#### 方式 2：通过 GitHub CLI

```bash
gh pr create \
  --base main \
  --head chore/ci-protection \
  --title "chore(ci): remove legacy audit gate workflow" \
  --body-file PR_DESCRIPTION.md
```

---

## PR 描述模板

```markdown
## Summary

Remove duplicate audit gate workflow and keep only the SSOT (Single Source of Truth) version to avoid confusion and reduce maintenance cost.

## Changes

### Deleted
- `.github/workflows/audit-gate.yml` (48 lines)
  - Reason: Duplicate functionality with formatting issues

### Kept
- `.github/workflows/audit-gate-ssot.yml` - Audit document gate (SSOT version)
- `.github/workflows/ci-compile-java17.yml` - Java 17 compile gate

## Why This Change

1. **Duplicate workflows**: Both `audit-gate.yml` and `audit-gate-ssot.yml` serve the same purpose
2. **SSOT version is better**:
   - ✅ Correct YAML formatting
   - ✅ Complete PR description validation (including empty check)
   - ✅ Clear error messages with fix instructions
   - ✅ Optional quality checks (continue-on-error: true)
   - ✅ Better output formatting
3. **Reduce maintenance cost**: Single source of truth is easier to maintain

## Audit Document

See: **docs/audit/audit-ci-branch-protection-20260127.md**

## Verification

After merge, all PRs to `main` should trigger:
- ✅ Audit Gate (SSOT) - Check for audit document
- ✅ CI - Java 17 Compile - Compilation check

## Risk Assessment

**Risk Level**: Low

- SSOT version contains all features from the legacy version
- No impact on existing PR review process
- Can rollback from Git history if needed

## Checklist

- [x] Audit document created and committed
- [x] Legacy workflow file deleted
- [x] SSOT workflow file verified
- [ ] PR created
- [ ] CI checks passed
- [ ] Code review completed
- [ ] Merged to main
```

---

## 验证清单

### 推送前
- [x] 审计文档已创建: `docs/audit/audit-ci-branch-protection-20260127.md`
- [x] 审计文档已提交: commit 461ed6a
- [x] 旧 workflow 已删除: commit d9b41db
- [ ] 推送到远程: `git push origin chore/ci-protection`

### PR 创建后
- [ ] PR 标题包含变更类型: `chore(ci): ...`
- [ ] PR 描述包含审计文档路径
- [ ] PR 描述包含变更摘要
- [ ] CI 门禁触发并通过:
  - [ ] Audit Gate (SSOT) - 检查审计文档
  - [ ] CI - Java 17 Compile - 编译检查

### 合并后
- [ ] 验证 main 分支只包含 SSOT 版本 workflow
- [ ] 验证后续 PR 的 CI 门禁正常工作

---

## 注意事项

1. **审计文档路径**: PR 描述必须包含 `docs/audit/audit-ci-branch-protection-20260127.md`，否则 Audit Gate 会失败
2. **CI 门禁**: 两个门禁都必须通过才能合并
3. **测试提交**: 分支中包含测试提交 (e1d1b1c, 6e4d87c)，可以考虑在合并前清理或 squash

---

**生成时间**: 2026-01-27  
**状态**: ⏳ 等待推送和创建 PR
