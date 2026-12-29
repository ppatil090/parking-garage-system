# Design system

Status: current. Last checked in full against the code: 29 December 2026.

**Direction:** the look comes from a new parking garage (D-026). Sealed concrete page, white panels, a blue parking sign, a lamp over each bay and cars seen from above. The floor plan is the one bold element; everything else stays plain.

- **Built with** Ant Design (NG-ZORRO) components and icons, and Tailwind classes (D-024). Style with classes in the template. Shared pieces are in `src/styles.css`, Ant's theme in `src/ant.less`.
- **Two exceptions to Ant:** drop-down menus are the browser's own (`<select class="ant-input">`), and the switch is `shared/switch.ts`. Ant's versions do not tell screen readers what they are.
- **Icons** come from Ant only, listed in `shared/icons.ts`. They always stand beside words and are hidden from screen readers.
- **Colours** are named after what they represent, at the top of `frontend/src/styles.css`, and work as classes such as `bg-panel`. `ant.less` repeats the ones Ant needs: change both. Blue marks what can be used, what is chosen and the current page. Green and red are for lamps, the bar of free spots, results and problems only.
- **Type:** headings and spot numbers use DIN, the lettering of road signs, where the computer has it. Text uses the system font. No fonts are downloaded.
- **Shape:** corners follow size: 16 pixels on panels, 10 on buttons and fields, 12 on the closed end of a bay. A bay is open at the bottom, where the car drives in. Only the pop-ups have a shadow, because they lie over the page.
- **Surfaces:** `.panel` is the white surface for things that belong together, such as a floor, a list or a form. Do not put one inside another.
- **Movement:** a car drives into its bay when it appears, and the bar of free spots changes length. Both stand still for people who ask their computer for less motion.
- **Header:** stays in view on wide screens. On a phone it scrolls away and shows the page names without icons.
- **Dashed outlines** are places not painted yet: choose one to add a spot, bay or floor.
- **Painted bars** in a stall mean "taken, with no car on record".
- **Choose, then act.** Choosing something on the plan opens it in the panel beside it, and the cursor moves there. On a phone the panel is above the plan, so this also scrolls to it.
- **Status is always written in words,** never shown by colour alone.
- **Money** is written as ₹150, without decimals when there are none. The pay button repeats the amount.
- **Tone:** say what happened and what to do next. "Level 1, Bay A, spot 3 is occupied. Choose another spot."
- Buttons and fields are at least 44 pixels high. Results and problems appear as pop-ups at the bottom left, over the page, so nothing moves and the panel's buttons stay free. A button that cannot work is replaced by the reason. Good news closes after 6 seconds. Problems stay until they are closed or the next action starts. If a page cannot load, it says so in place, with "Try again".
