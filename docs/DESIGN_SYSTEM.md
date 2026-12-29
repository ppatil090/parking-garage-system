# Design system

Status: current. Last checked in full against the code: 29 December 2026.

**Direction:** the look comes from a parking garage. Concrete page, asphalt floors, white painted stalls, blue road signs. The floor plan is the one bold element; everything else stays plain.

- **Colours** are named after what they represent, at the top of `frontend/src/styles.css`. Yellow marks the chosen spot and the current page only.
- **Type:** headings and spot numbers use DIN, the lettering of road signs, where the computer has it. Text uses the system font. No fonts are downloaded.
- **Shape:** square corners, because painted lines and signs have them. The one rounded shape is a car.
- **Dashed outlines** are places not painted yet: choose one to add a spot, bay or floor.
- **Painted bars** in a stall mean "taken, with no car on record".
- **Choose, then act.** Choosing something on the plan opens it in the panel beside it, and the cursor moves there. On a phone the panel is above the plan, so this also scrolls to it.
- **Status is always written in words,** never shown by colour alone.
- **Tone:** say what happened and what to do next. "Level 1, Bay A, spot 3 is occupied. Choose another spot."
- Buttons and fields are at least 44 pixels high. Results and problems appear as pop-ups at the bottom, over the page, so nothing moves. A button that cannot work is replaced by the reason. Good news closes after 6 seconds. Problems stay until they are closed or the next action starts. If a page cannot load, it says so in place, with "Try again".
