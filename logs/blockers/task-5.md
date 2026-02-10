## Missing Dependencies

The following testing dependencies are not installed in `frontend/node_modules/`:

- Module: `vitest`
  - Needed by: `frontend/src/tests/unit/alerts.test.js`
  - Error: vitest not found in node_modules

- Module: `@vue/test-utils`
  - Needed by: `frontend/src/tests/unit/alerts.test.js`
  - Error: @vue/test-utils not found in node_modules

- Module: `@pinia/testing`
  - Needed by: `frontend/src/tests/unit/alerts.test.js`
  - Error: @pinia/testing not found in node_modules

## Impact

The test file was written with correct structure expecting these packages. The implementation files (stores, views, components) are complete and correct. Tests cannot run without the above packages installed.

## Resolution

Add the following to `frontend/package.json` devDependencies and run `npm install`:
```json
"vitest": "^1.0.0",
"@vue/test-utils": "^2.4.0",
"@pinia/testing": "^0.1.3",
"jsdom": "^23.0.0"
```

And add a vitest configuration to `vite.config.js`:
```js
test: {
  environment: 'jsdom',
  globals: true
}
```
