import { Container, ContainerModule } from 'inversify';
import {
    configureModelElement, configureViewerOptions, loadDefaultModules,
    ConsoleLogger, LogLevel, TYPES,
    SGraphImpl, SGraphView, SLabelImpl, SLabelView,
    RectangularNode, RectangularNodeView, DiamondNode, DiamondNodeView,
} from 'sprotty';

/** 
 * Creates the DI container for one conceptual diagram, rendered into the div with id `clientId`.
 * 
 * @param clientId The id of the div that will contain the diagram.
 * 
 * @returns The DI container for the conceptual diagram.
 */
export function createConceptualDiagramContainer(clientId: string): Container {
    const module = new ContainerModule((bind, unbind, isBound, rebind) => {
        rebind(TYPES.ILogger).to(ConsoleLogger).inSingletonScope();
        rebind(TYPES.LogLevel).toConstantValue(LogLevel.warn);
        const context = { bind, unbind, isBound, rebind };
        // Must match ConceptualModelType on the server.
        configureModelElement(context, 'graph', SGraphImpl, SGraphView);
        configureModelElement(context, 'node:entity', RectangularNode, RectangularNodeView);
        configureModelElement(context, 'label:entity-name', SLabelImpl, SLabelView);
        configureModelElement(context, 'node:relationship', DiamondNode, DiamondNodeView);
        configureModelElement(context, 'label:relationship-name', SLabelImpl, SLabelView);
        configureViewerOptions(context, {
            needsClientLayout: true,  // vbox layout is used on the server side, so no layout is needed on the client side
            baseDiv: clientId
        });
    });
    const container = new Container();
    loadDefaultModules(container);
    container.load(module);
    return container;
}