# Key Rules

## Casing
- Must use `lowerCamelCase`.
- No spaces, dots, or hyphens. Underscores allowed only in the `wfg_ltv_econ` namespace.

## Structure (strict order, left to right)
```
[ui] [atomic prefixes] Subject [Variant]
```
1. **`ui`** - present only when the value is inserted directly into the UI. Omitted for registry entries, data bindings, ledger constants, and other non-UI consumers.
2. **Atomic prefixes** — rigid hierarchy (see table). A capital letter marks the start of a new atomic prefix. A key is allowed to have no atomic prefix.
3. **Subject / domain** — camelCase free text naming what the string is about.
4. **Variant** — optional trailing marker: digit (`1`, `2`) or short tag (`Short`, `Lowercase`, `WithValue`).

## Atomic prefix hierarchy
Ordered, left to right. A key may skip layers but may not reorder them.

| # | Prefix | Layer |
|---|--------|-------|
| 1 | `Dialog` | container |
| 2 | `Table` | container |
| 3 | `Checkbox` | container |
| 4 | `Btn` | container |
| 5 | `Tp` | container |
| 6 | `Stat` | role |
| 7 | `Goal` | role |
| 8 | `Param` | role |
| 9 | `Title` / `Txt` / `Desc` | terminal role (exactly one) |

`Btn`, `BtnTitle`, `BtnTxt` are **not** three prefixes; `Btn` is one atomic prefix; `Title` and `Txt` are separate role prefixes that follow it.

## Examples
- `uiBtnTitleFactionHangar` -> `ui` + `Btn` + `Title` + subject
- `uiTableTpTxtCreditReserves` -> `ui` + `Table` + `Tp` + `Txt` + subject
- `uiDialogBtnTitleTradeMissionDispatch` -> `ui` + `Dialog` + `Btn` + `Title` + subject
- `uiTpTitleOwnedHulls1` -> `ui` + `Tp` + `Title` + subject + variant
- `suspicionLevel0Txt` -> subject + variant (non-UI, no `ui` prefix)
- `FACTION_FLEET_MAINTENANCE_DESC` -> legacy constant