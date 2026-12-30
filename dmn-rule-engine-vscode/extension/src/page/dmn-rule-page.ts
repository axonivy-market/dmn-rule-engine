import { commands, type ExtensionContext, l10n, Uri, ViewColumn, window, workspace } from 'vscode';
import type { Messenger } from 'vscode-messenger';
import { projectDataClasses } from '../data-classes/project-data-classes';
import { pageDataClasses, ruleDmn } from './page-data';
import { ApplyRequest, PageDataRequest, SkipNotification } from './page-protocol';
import { createWebViewContent, webviewRoot } from './webview-helper';

export type RuleFile = { uri: Uri; model: string; project: string };

export const openDmnRulePage = (context: ExtensionContext, messenger: Messenger, rule: RuleFile) => {
  const root = webviewRoot(context, 'dmn-rule-page');
  const panel = window.createWebviewPanel('dmnRuleEngine.dmnRulePage', l10n.t('DMN Rule {0}', rule.model), ViewColumn.Active, {
    enableScripts: true,
    retainContextWhenHidden: true,
    localResourceRoots: [root]
  });
  const fromPage = { sender: messenger.registerWebviewPanel(panel) };
  const dataClasses = () => projectDataClasses(rule.project);
  let closed = false;
  const handlers = [
    messenger.onRequest(PageDataRequest, async () => ({ model: rule.model, dataClasses: pageDataClasses(await dataClasses()) }), fromPage),
    messenger.onRequest(
      ApplyRequest,
      async ({ input, output }) => {
        const projectClasses = await dataClasses();
        if (closed) {
          return {};
        }
        const result = ruleDmn(rule.model, input, output, projectClasses);
        if (result.withoutFields) {
          return { error: l10n.t('{0} has no field that can be a column of a decision table.', result.withoutFields) };
        }
        await workspace.fs.writeFile(rule.uri, new TextEncoder().encode(result.dmn));
        // the page has to receive the answer before it closes
        setTimeout(() => panel.dispose());
        return {};
      },
      fromPage
    ),
    messenger.onNotification(SkipNotification, () => panel.dispose(), fromPage)
  ];
  panel.onDidDispose(() => {
    closed = true;
    handlers.forEach(handler => handler.dispose());
    commands.executeCommand('vscode.open', rule.uri);
  });
  panel.webview.html = createWebViewContent(context, panel.webview, 'dmn-rule-page');
};
