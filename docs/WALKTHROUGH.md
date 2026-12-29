# Walkthrough

## Seven-minute demo

1. **Garage page.** 40 spots free, 8 taken. Tick "Available only".
2. **Check in** a car to a free spot. Try the same plate again: refused, and the message names the spot.
3. **Check out** by clicking the car. Open **History**: both times are there.
4. **Mark a spot occupied** by hand, then try to do the reverse on a spot with a car. There is no button, and the API refuses too.
5. **Switch login on.** Sign in as `attendant`: no layout page. Sign in as `admin`: open layout setup and the audit log, then switch login off.
6. **API page** (`/api-docs`). Follow the four steps at its top. The website uses exactly these calls.

Files worth having open: `ParkingService.java`, `V1__create_garage.sql`, `ParkingApiTests.java`.
