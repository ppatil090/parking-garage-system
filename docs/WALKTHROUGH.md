# Walkthrough

## Nine-minute demo

Check first that login and payments are both off. Steps 1 to 4 and 7 show the scope of the brief. Steps 5 and 6 are extras.

1. **Garage page.** 40 spots free, 8 taken. Tick "Available only".
2. **Check in** a car to a free spot. Try the same plate again: refused, and the message names the spot.
3. **Check out** by clicking the car. Open **History**: both times are there.
4. **Mark a spot occupied** by hand, then try to do the reverse on a spot with a car. There is no button, and the API refuses too.
5. **Switch login on.** Sign in as `attendant`: no layout page. Sign in as `admin`: open layout setup and the audit log, then switch login off.
6. **Payments.** On the Payments page, switch them on. Check out a parked car: the amount appears. Pay with "Declined", then "No answer the first time" twice. The list shows one declined and one paid. Switch payments off again.
7. **API page** (`/api-docs`). Follow the four steps at its top. The website uses exactly these calls.

Files worth having open: `ParkingService.java`, `V1__create_garage.sql`, `ParkingApiTests.java`.
