/**
 * CSS files are imported for their side effect only: webpack's style-loader injects them into the
 * page. This declaration lets TypeScript accept those imports.
 */
declare module '*.css';
