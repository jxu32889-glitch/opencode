# 用自定义 API 驱动仓库任务

仓库成员可以在 Issue 或同仓库 PR 评论中发送 `/oc <任务描述>`，或者从 Actions 手动运行 **OpenCode task** 并填写任务。工作流使用 OpenCode CLI 和仓库配置的自定义 API 执行任务；通过检查后，会构建 Linux x64 CLI、上传可下载的 Actions artifact，并为代码改动创建分支和 PR。

## 一次性配置

在仓库 **Settings → Secrets and variables → Actions** 中配置：

| 名称                    | 类型     | 内容                                                                     |
| ----------------------- | -------- | ------------------------------------------------------------------------ |
| `OPENCODE_API_KEY`      | Secret   | 自定义 API 密钥                                                          |
| `OPENCODE_API_BASE_URL` | Variable | OpenAI Chat Completions 兼容 API 地址，例如 `https://api.example.com/v1` |
| `OPENCODE_MODEL`        | Variable | 服务端使用的模型 ID，例如 `my-coder-model`                               |

本 workflow 当前使用 OpenAI-compatible provider，API endpoint 必须使用 HTTPS。密钥只传给 OpenCode 执行步骤；创建 PR 的写权限只授予后续独立 job。仅仓库 OWNER、MEMBER、COLLABORATOR 可通过评论触发；来自 fork 的 PR 不执行。

在 **Settings → Actions → General → Workflow permissions** 中允许 GitHub Actions 创建和批准 pull request。仓库可默认保持只读权限，工作流会单独给 PR job 授予写权限。

## 使用与下载

在 Issue 或同仓库 PR 评论中发送：

```text
/oc 修复登录页面在窄屏下的布局，并添加相应测试
```

工作流会运行 `bun run check`、修改包的测试和 Linux x64 CLI 构建。完成后可在 **Actions → 对应运行 → Artifacts** 下载 `opencode-linux-x64-<run id>`，保留 30 天。若有代码改动，会另开 PR，并在验证和打包成功后请求 GitHub auto-merge；机器人不会直接提交到目标分支。

若希望完全免人工审 PR，请在仓库 **Settings → General → Pull Requests** 启用 **Allow auto-merge**，并在 `dev` 的分支保护中保留 CI 必需检查、移除需要人工批准的规则。GitHub 会在必需检查通过后自动 squash 合并；未通过的 PR 会保持打开状态。不要移除检查作为启用自动合并的替代方案。

## 发布 GitHub Release

发布使用单独的 **OpenCode CLI release** 手动工作流，只发布通过完整检查的 Linux x64 CLI。若要在发布前要求人工审批，请在 **Settings → Environments** 创建 `opencode-release` 环境并配置 Required reviewers。之后在 Actions 运行该工作流，选择默认分支并输入 `vMAJOR.MINOR.PATCH` 格式的 tag。

此自动化不使用生产签名凭据，不构建 macOS、Windows 或桌面安装包，也不会调用仓库现有的官方签名发布流程。
