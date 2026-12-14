//@ts-check

'use strict';

const path = require('path');

/** @typedef {import('webpack').Configuration} WebpackConfig **/

/**
 * Bundles the webview into `extension/pack/webview.js`: the path sprotty-vscode's
 * WebviewPanelManager loads by default.
 *
 * @type WebpackConfig
 */
const webviewConfig = {
    target: 'web',
    entry: './src/main.ts',
    output: {
        path: path.resolve(__dirname, '../extension/pack'),
        filename: 'webview.js',
        clean: true
    },
    // Not webpack's development default (eval-based): the webview's Content Security Policy
    // forbids eval, so the bundle would fail to run.
    devtool: 'source-map',
    resolve: {
        extensions: ['.ts', '.js'],
        alias: {
            // One inversify for everyone: sprotty require()s the CommonJS build, so our ES imports
            // must not pull in the ESM build, or two containers' worth of classes end up in the bundle.
            // `$` matches the bare specifier only. The paths in tsconfig.json mirror this for types.
            inversify$: require.resolve('inversify')
        }
    },
    module: {
        rules: [
            {
                test: /\.ts$/,
                exclude: /node_modules/,
                use: 'ts-loader'
            },
            {
                // style-loader injects <style> tags, which the webview's CSP allows ('unsafe-inline')
                test: /\.css$/,
                use: ['style-loader', 'css-loader']
            }
        ]
    }
};

module.exports = [webviewConfig];
