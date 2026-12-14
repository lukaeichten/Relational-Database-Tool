import * as vscode from 'vscode';
import { LanguageClient } from 'vscode-languageclient/node';
import { createLanguageClient } from './languageClient';

let client: LanguageClient | undefined;

/** 
 * Starts the RDML language server when the first .rdml file is opened.
 */
export async function activate(context: vscode.ExtensionContext): Promise<void> {
    client = createLanguageClient(context);
    await client.start();
}

/**
 *  Stops the language server. 
 */
export async function deactivate(): Promise<void> {
    await client?.stop();
}

