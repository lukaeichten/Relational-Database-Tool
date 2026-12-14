import * as vscode from 'vscode';
import { LanguageClient } from 'vscode-languageclient/node';
import { createLanguageClient } from './languageClient';
import { LspWebviewPanelManager } from 'sprotty-vscode/lib/lsp';

let client: LanguageClient | undefined;

/** 
 * Starts the RDML language server when the first .rdml file is opened.
 */
export async function activate(context: vscode.ExtensionContext): Promise<void> {
    client = createLanguageClient(context);
    await client.start();

    const panelManager = new LspWebviewPanelManager({
        extensionUri: context.extensionUri,
        languageClient: client,
        defaultDiagramType: 'rdml-conceptual',
        supportedFileExtensions: ['.rdml'],
    });
    context.subscriptions.push(vscode.commands.registerCommand(
        'rdmt.conceptual.open', 
        (uri?: vscode.Uri) => {
            const target = uri ?? vscode.window.activeTextEditor?.document.uri;
            return target && panelManager.openDiagram(target, {
                diagramType: 'rdml-conceptual',
                reveal: true,
            });
        }
    ));
}

/**
 *  Stops the language server. 
 */
export async function deactivate(): Promise<void> {
    await client?.stop();
}

