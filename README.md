# Crepes'hona

Crepes'hona is a console app for ordering crepes: pick one from the menu or build your own, adjust it, pay, and track the order until pickup.

Coursework for Object Oriented Programming (`5COSC018C`), group `00024685`, `00023434`, `00024650`.

**Chosen product type:** crepes, both sweet and savory.

## Quick start

You need **Java 17 or newer**. Run these commands from the project root.

**Linux / macOS (bash or zsh)**

```bash
javac -d out $(find src -name '*.java')
java -cp out crepe.app.Main
```

**Windows (PowerShell)**

```powershell
javac -d out (Get-ChildItem src -Filter *.java -Recurse).FullName
java -cp out crepe.app.Main
```

The app is menu-driven: type the number of an option and press Enter.

To run the tests, compile them together with the sources:

```bash
javac -d out $(find src test -name '*.java')
java -cp out crepe.CrepeSystemTest
```

## What you can do

### Order a ready-made crepe

There are six signature recipes, three sweet and three savory. Each has core ingredients and a sauce that stay as they are, plus optional ingredients you can remove. Removing them is free, so the price does not change.

### Build your own

You choose step by step, and the current price is shown after each choice:

| Step | How many |
| --- | --- |
| Category (sweet or savory) | exactly 1 |
| Base | exactly 1 |
| Main filling | exactly 1 |
| Add-ons | 0 to 3 |
| Sauces | 0 to 2 |
| Extras | optional |

You need at least one add-on or sauce, and all ingredients must belong to the chosen category.

### Change your mind

- Add **extra portions** to any crepe. Each extra can be added once, must match the crepe's category, and cannot be a base or a sauce.
- On a custom crepe you can also add or remove add-ons and sauces.
- **Undo** your changes one by one. Every item in the cart keeps its own history until checkout.

### Pay and pick up

Orders of **150,000 UZS or more** get a **10% discount** automatically.

You can pay in one of two ways:

- **Card:** the payment is simulated and succeeds about 85% of the time. If it fails, the order waits as *Pending Payment*, and you can retry or cancel.
- **Cash on pickup:** the order is confirmed straight away. You pay when you collect it, then confirm the pickup to complete it.

An order can be cancelled any time before it is completed. If it was already paid, the money is refunded.

### Come back later

Orders are saved to `orders.json` in the folder you run the app from. You can browse your history and reorder an old order at today's prices.

If that file gets damaged, the app does not overwrite it. It keeps a timestamped copy (`orders.json.corrupt.…`), warns you, and starts fresh.

## Design patterns

### Builder (creational)

**Where:** `CrepeBuilder`

**Why:** a custom crepe takes several choices, and the rules depend on how those choices combine. Passing everything to one constructor would be hard to read and easy to get wrong. The builder collects the choices one at a time and validates them all in `build()`. The `CustomCrepe` constructor is package-private, so code outside the `product` package cannot skip those checks.

### Decorator (structural)

**Where:** `CrepeComponent`, `CrepeDecorator`, `ExtraIngredientDecorator`

**Why:** any crepe can get any mix of extras. A subclass for every combination would be impossible to maintain. Instead, each extra wraps the crepe and adds its own price and portion. It works the same way for ready-made and custom crepes. Removing an extra rebuilds the chain without it.

### Command (behavioral)

**Where:** `CustomizationCommand`, `UndoManager`, and the `Add…Command` / `Remove…Command` classes

**Why:** we wanted undo. Each change is an object that knows how to apply itself (`execute()`), reverse itself (`undo()`) and describe itself. Every cart item has its own `UndoManager`, which keeps those objects in a stack, so the latest change is undone first.

## OOP principles

| Principle | How we use it |
| --- | --- |
| **Encapsulation** | Fields are `private` or `protected`, collections are exposed read-only, and an invalid change throws `BusinessRuleException`. |
| **Inheritance** | `ReadyMadeCrepe` and `CustomCrepe` extend `Crepe`; `ExtraIngredientDecorator` extends `CrepeDecorator`. |
| **Abstraction** | The main workflows depend on `CrepeComponent`, `CustomizationCommand`, `PaymentMethod`, `OrderRepository` and `Notification`, which describe what something does, not how. |
| **Polymorphism** | The cart treats every kind of crepe as a `CrepeComponent`, `UndoManager` runs any command, and `OrderService` accepts any `PaymentMethod`. |

## Project structure

```
src/crepe/
├── app/           console menu and input handling
├── product/       menu, recipes, Builder and Decorator
├── cart/          cart, discount, undo commands
├── order/         orders, history, receipts
├── payment/       card, cash and refunds
├── persistence/   saving orders to JSON
├── notification/  messages shown to the user
└── exception/     custom exceptions
test/crepe/      tests
```

## Team

| Student ID | Git username | Contribution |
| --- | --- | --- |
| `00024685` | `Winner-121` / `Winner` / `Jahongir` | Repository setup, product catalog, Builder and Decorator |
| `00023434` | *(add Git username)* | Cart, discount, Command pattern and undo |
| `00024650` | *(add Git username)* | Orders, payments and refunds, JSON storage, console UI, tests |

## Assumptions

- All prices are whole Uzbek soums (UZS).
- The discount is rounded down to a whole soum.
- Payments and refunds are simulated; no real money is involved.
