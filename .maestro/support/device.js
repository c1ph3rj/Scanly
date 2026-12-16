// Runs one action of support/device_bridge.py, given as DO.
var response = http.post(BRIDGE + '/' + DO, { body: '' })
if (!response.ok) {
    throw new Error(DO + ' failed: ' + response.body)
}
