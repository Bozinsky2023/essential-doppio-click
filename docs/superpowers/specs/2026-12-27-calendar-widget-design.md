# Calendar widget: design

**Why:** see the month and the Hotmail events on the home screen of a Nothing phone, without opening Outlook.

**Goals**
- Separate app (module `calendar`) in this repository; "Essential double click" does not change.
- 4x4 widget: month grid, dot on days with events, today in a red circle, arrows to change month, next events.
- Resizable down to 2x2: today's date and the next event.
- Nothing look: black, white, greys, red accent, free dot-matrix font, automatic light and dark theme.
- Tapping a day or an event opens the calendar app.
- Refresh when the phone calendar changes and at midnight.

**Non-goals:** creating or editing events, direct login to Microsoft, network access.

**Approaches**
- A (chosen): read the phone calendar, which Android syncs with Hotmail. No password, no network permission.
  The account must be on the phone.
- B: Microsoft Graph. Independent from the phone calendar, but needs an app registration, a login and network access.

**Limits:** Nothing's own font is proprietary, so a similar free one is used. Nothing OS 5 has to be tested on the phone.

**Left to the builder:** code structure, exact spacing, event count per size.
