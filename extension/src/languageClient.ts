import * as net from 'net';
import * as path from 'path';
import * as vscode from 'vscode';
import { LanguageClient, LanguageClientOptions, ServerOptions, StreamInfo } from 'vscode-languageclient/node';

const CLIENT_ID = 'rdml';
const CLIENT_NAME = 'RDML Language Server';
/** If set, connect to a server started with `./gradlew runSocketServer` instead of launching one. */
const DEBUG_PORT_ENV = 'RDML_SERVER_PORT';

/**
 * Creates the client for the RDML language server (not yet started).
 *
 * @param context the extension context, used to locate the bundled server
 * @returns the language client; call `start()` on it
 */
export function createLanguageClient(context: vscode.ExtensionContext): LanguageClient {
    const clientOptions: LanguageClientOptions = {
        documentSelector: [{ scheme: 'file', language: 'rdml' }],
        synchronize: { fileEvents: vscode.workspace.createFileSystemWatcher('**/*.rdml') },
    };
    return new LanguageClient(CLIENT_ID, CLIENT_NAME, createServerOptions(context), clientOptions);
}

function createServerOptions(context: vscode.ExtensionContext): ServerOptions {
    const port = process.env[DEBUG_PORT_ENV];
    return port ? connectToSocket(Number(port)) : launchBundledServer(context);
}

/** 
 * Starts the server that `./gradlew build` installs into `extension/server/`, over stdio.
 * 
 * @param context the extension context, used to locate the bundled server
 * 
 * @returns the server options for the language client
 */
function launchBundledServer(context: vscode.ExtensionContext): ServerOptions {
    // TODO: how does this work on Windows? does it need a .bat file?
    const command = context.asAbsolutePath(path.join('server', 'bin', 'rdml-language-server'));
    const javaHome = vscode.workspace.getConfiguration('rdmt.server').get<string>('javaHome');
    const env = javaHome ? { ...process.env, JAVA_HOME: javaHome } : process.env;
    return { command, options: { env } };
}

/** 
 * Connects to an already running server, so it can run under a Java debugger.
 * 
 * @param port the port to connect to
 * @returns the server options for the language client
 */
function connectToSocket(port: number): ServerOptions {
    return () => new Promise<StreamInfo>((resolve, reject) => {
        const socket = net.connect({ port }, () => resolve({ reader: socket, writer: socket }));
        socket.once('error', reject);
    });
}