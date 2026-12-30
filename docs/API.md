# API

Status: current. The answers below were captured from version 0.6.0 with made-up plates: 30 December 2026.

The website uses only these calls, and other systems can use the same ones. While the application runs, `/api-docs` describes every call and field and lets you try them. That page is made from the code. The full table of calls and refusals is in [SPEC.md](SPEC.md#first-version).

## The rules every call shares

| Rule | How |
| --- | --- |
| One address | Everything is under `/api/v1`, except `/health` |
| One error format | RFC 9457 problem details, with a stable `code` for programs and a plain `detail` for people |
| Refusals mean something | 409 the garage is not in the right state, 402 an amount is due, 400 the input is wrong, 401 sign in, 403 not allowed |
| Safe when busy | 429 and 503 say when to try again, and nothing is saved |
| Lists come in pages | `items`, `page`, `size` and `total` |
| Times | Set by the server, in UTC |

## An example, from free spot to history

These examples assume that login and payments are off, as they are at first.

```bash
API=http://localhost:4200/api/v1
```

**Find free spots**

```bash
curl "$API/spots?status=available&size=2"
```

```json
{"items":[{"id":3,"floorId":1,"floor":"Level 1","bayId":1,"bay":"Bay A","number":"3","status":"available"},
          {"id":4,"floorId":1,"floor":"Level 1","bayId":1,"bay":"Bay A","number":"4","status":"available"}],
 "page":0,"size":2,"total":40}
```

**Check a car in**

```bash
curl -X POST "$API/check-ins" -H "Content-Type: application/json" -d '{"licensePlate":"DEMO 901","spotId":3}'
```

```json
{"id":12,"licensePlate":"DEMO901","spotId":3,"spot":"Level 1, Bay A, spot 3",
 "checkedInAt":"2026-12-30T07:21:53.055Z","checkedOutAt":null}
```

**Try the same car again, in another spot.** The plate is written differently, and it is still the same car. The answer is a 409:

```json
{"detail":"This car is already parked in Level 1, Bay A, spot 3.","status":409,"title":"Conflict","code":"car_already_parked"}
```

**Check it out**

```bash
curl -X POST "$API/check-outs" -H "Content-Type: application/json" -d '{"licensePlate":"DEMO901"}'
```

```json
{"id":12,"licensePlate":"DEMO901","spotId":3,"spot":"Level 1, Bay A, spot 3",
 "checkedInAt":"2026-12-30T07:21:53.055Z","checkedOutAt":"2026-12-30T07:21:53.124Z"}
```

The record stays in the history: `GET /parking-records?plate=DEMO901`.

## What a refusal looks like

| Attempt | Status and `code` | `detail` |
| --- | --- | --- |
| Park in a taken spot | 409 `spot_occupied` | Level 1, Bay A, spot 3 is occupied. Choose another spot. |
| Mark a spot free while a car is in it | 409 `car_parked_here` | A car is parked in Level 1, Bay A, spot 3. Check it out instead. |
| Send a plate that is not a plate | 400 `invalid_input` | Enter a licence plate of 2 to 12 letters and digits. |

Wrong input also gets an `errors` list with each field at fault.

## Try the race yourself

Six cars ask for spot 3 at the same moment. In a Mac or Linux terminal, with the application running and the spot free:

```bash
for i in 1 2 3 4 5 6; do curl -s -o /dev/null -w "%{http_code}\n" -X POST http://localhost:4200/api/v1/check-ins -H "Content-Type: application/json" -d "{\"licensePlate\":\"DEMO91$i\",\"spotId\":3}" & done; wait
```

```
201
409
409
409
409
409
```

One car is in, five are refused. Which car wins can differ each time. The reason is in [Design choices](DESIGN_CHOICES.md#the-one-that-matters-most-the-database-refuses-the-second-car).
