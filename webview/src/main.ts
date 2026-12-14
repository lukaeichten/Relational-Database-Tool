import 'reflect-metadata';
import 'sprotty/css/sprotty.css';
import 'sprotty-vscode-webview/css/sprotty-vscode.css';
import '../css/rdml.css';
import { Container } from 'inversify';
import { SprottyStarter } from 'sprotty-vscode-webview';
import { SprottyDiagramIdentifier } from 'sprotty-vscode-protocol';
import { createConceptualDiagramContainer } from './di.config';

/**
 * Starts sprotty in the webview once the extension sends the diagram to show. 
 */
class RdmlSprottyStarter extends SprottyStarter {
    protected createContainer(identifier: SprottyDiagramIdentifier): Container {
        return createConceptualDiagramContainer(identifier.clientId);
    }
}

new RdmlSprottyStarter().start();