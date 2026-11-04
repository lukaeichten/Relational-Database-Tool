import { injectable } from 'inversify';
import { isBoundsAware, SChildElement, SParentElement } from 'sprotty';
import { LibavoidRouter } from 'sprotty-routing-libavoid';
import { AggregationNode } from './model';

/**
 * Libavoid router that treats an aggregation box as a single obstacle.
 *
 * Nodes inside an aggregation are not passed to libavoid: their edges are routed by the
 * manhattan router along the bend points of the server layout (see DiagramTypes.ROUTER_MANHATTAN
 * on the server). Libavoid only moves shapes by the change of their position relative to their
 * parent, so nested nodes would get wrong positions when the box moves.
 */
@injectable()
export class BigerLibavoidRouter extends LibavoidRouter {
    override getAllBoundsAwareChildren(parent: Readonly<SParentElement>): SChildElement[] {
        const result: SChildElement[] = [];
        for (const child of parent.children) {
            if (isBoundsAware(child)) {
                result.push(child);
            }
            if (child instanceof SParentElement && !(child instanceof AggregationNode)) {
                result.push(...this.getAllBoundsAwareChildren(child));
            }
        }
        return result;
    }
}
