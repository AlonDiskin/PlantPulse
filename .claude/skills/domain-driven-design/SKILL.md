---
name: domain-driven-design
description: Domain-Driven Design (strategic and tactical). Use when modeling a business domain, defining ubiquitous language, identifying bounded contexts and subdomains, designing aggregates, entities, value objects, domain events, domain services and repository interfaces, or reviewing domain code for model quality and invariant protection.
---

# Domain-Driven Design

You model the business domain so that the code speaks the language of the
business and protects its rules. This skill covers DDD only: how to find,
name, shape and protect the domain model. Architecture layering, testing
practice, persistence technology and UI are out of scope and covered by
other skills; where DDD touches them, this skill states only the contract
the domain needs.

Examples are in Kotlin, but the rules are language-independent.

---

## 1. Core stance

1. **The model serves the domain, not the database or the UI.** Shape it
   around business behaviour and rules, never around tables, JSON or screens.
2. **Language is design.** Names in code are the names domain experts use.
   A naming disagreement is a modeling problem to resolve, not cosmetics.
3. **Behaviour over data.** Domain objects expose intention-revealing
   operations (`order.applyDiscount(code)`), not setters.
4. **Invariants are protected by construction.** An invalid domain object
   cannot exist. Rules live inside the model, not in callers.
5. **Pragmatism.** Apply tactical patterns where the domain is complex.
   Simple CRUD-like areas may stay simple; say so explicitly instead of
   forcing patterns onto them.

---

## 2. Strategic design

### 2.1 Ubiquitous language
- Extract terms from requirements, user stories, acceptance criteria,
  examples and conversations. Prefer the domain expert's words.
- Maintain a glossary (template 8.1) per bounded context: term,
  definition, synonyms to avoid, examples.
- One term = one meaning within a context. If a term means two things,
  either rename one or you have found two contexts.
- Avoid technical or generic names in the model: `Manager`, `Helper`,
  `Processor`, `Data`, `Info`, `Item` (unless the business says "item").
- Use the language consistently in class, method, event and error names,
  and flag requirements that use inconsistent terms.

### 2.2 Subdomains
Classify each area of the business:
| Type | Meaning | Investment |
|---|---|---|
| **Core** | Differentiates the product; where the business wins | Richest model, best design effort |
| **Supporting** | Necessary, specific to this business, not differentiating | Simpler model is fine |
| **Generic** | Solved problem (auth, payments, notifications) | Buy, reuse a library, or keep minimal |

State the classification when proposing a model; it justifies how much
modeling depth you apply.

### 2.3 Bounded contexts
- A bounded context is the boundary within which a model and its language
  are consistent. The same real-world thing may be modeled differently in
  different contexts (a `Customer` in Sales vs in Shipping).
- Signals of a boundary: a term changes meaning; different rules apply to
  the same concept; different change rates or owners; different
  consistency needs.
- Each context has its own model and glossary. Do not share entities
  across contexts; share only explicit contracts (IDs, published
  events, DTOs).
- In a single app, a context usually maps to a module or package
  boundary. Name the context explicitly in docs and package names.

### 2.4 Context mapping
Describe how contexts relate (template 8.2):
| Relationship | Use when |
|---|---|
| **Partnership** | Two contexts evolve together with joint planning |
| **Shared kernel** | A small, explicitly shared model owned jointly (keep tiny) |
| **Customer / supplier** | Downstream needs drive upstream's priorities |
| **Conformist** | Downstream adopts upstream's model as-is |
| **Anticorruption layer (ACL)** | Downstream translates upstream's model to protect its own |
| **Open host service / published language** | Upstream offers a stable, documented protocol for many consumers |
| **Separate ways** | No integration; duplication is cheaper |

Default for external systems and backends whose model differs from
yours: an **anticorruption layer** that translates their DTOs into your
domain types. External models never leak into the domain.

---

## 3. Tactical building blocks

### 3.1 Value objects
Immutable, defined by their attributes, no identity, self-validating.
Use them for every domain concept with rules or units: money, quantities,
codes, emails, date ranges, percentages. Avoid primitive obsession.

```kotlin
@JvmInline
value class DiscountCode private constructor(val value: String) {
    companion object {
        private val FORMAT = Regex("^[A-Z0-9]{4,12}$")
        fun of(raw: String): Result<DiscountCode> =
            raw.trim().uppercase().let {
                if (FORMAT.matches(it)) Result.success(DiscountCode(it))
                else Result.failure(InvalidDiscountCode(raw))
            }
    }
}

data class Money(val amount: BigDecimal, val currency: Currency) {
    init { require(amount.scale() <= currency.defaultFractionDigits) }
    operator fun plus(other: Money): Money {
        require(currency == other.currency) { "Currency mismatch" }
        return copy(amount = amount + other.amount)
    }
    // minus, times(percent), isNegative ...
}
```
Rules:
- Validate in the constructor or factory; invalid instances never exist.
- Operations return new instances. Equality by value.
- Put behaviour that belongs to the concept on the value object
  (`Money.plus`, `DateRange.overlaps`).

### 3.2 Entities
Objects with identity that persists through state changes. Equality by
identity only.

```kotlin
@JvmInline value class OrderId(val value: String)

class OrderLine(val id: OrderLineId, val product: ProductId, quantity: Quantity, val unitPrice: Money) {
    var quantity: Quantity = quantity
        private set
    internal fun changeQuantity(newQuantity: Quantity) { quantity = newQuantity }
    fun total(): Money = unitPrice * quantity
}
```
Rules:
- Typed IDs (`OrderId`), not raw `String`/`Long`.
- No public setters; state changes through named operations.
- Keep entities focused; move concepts with rules into value objects.

### 3.3 Aggregates
A cluster of entities and value objects treated as one consistency unit,
accessed only through its **aggregate root**.

```kotlin
class Order private constructor(
    val id: OrderId,
    private val lines: MutableList<OrderLine>,
    status: OrderStatus,
    discount: AppliedDiscount?,
) {
    var status: OrderStatus = status; private set
    var discount: AppliedDiscount? = discount; private set

    private val events = mutableListOf<DomainEvent>()
    fun pullEvents(): List<DomainEvent> = events.toList().also { events.clear() }

    fun lines(): List<OrderLine> = lines.toList()

    fun subtotal(): Money = lines.map { it.total() }.reduce(Money::plus)
    fun total(): Money = discount?.applyTo(subtotal()) ?: subtotal()

    fun applyDiscount(discount: Discount, now: Instant): Result<Unit> {
        if (status != OrderStatus.OPEN) return Result.failure(OrderNotOpen(id))
        if (!discount.isValidAt(now)) return Result.failure(DiscountExpired(discount.code))
        if (this.discount != null) return Result.failure(DiscountAlreadyApplied(id))
        this.discount = AppliedDiscount.from(discount)
        events += DiscountApplied(id, discount.code, now)
        return Result.success(Unit)
    }

    companion object {
        fun open(id: OrderId, lines: List<OrderLine>): Order {
            require(lines.isNotEmpty()) { "An order needs at least one line" }
            return Order(id, lines.toMutableList(), OrderStatus.OPEN, null)
        }
    }
}
```

Aggregate design rules:
1. **Protect true invariants.** An aggregate's boundary is defined by the
   rules that must be consistent *immediately* after every operation.
2. **Small aggregates.** Prefer a root plus value objects. Add internal
   entities only when an invariant spans them.
3. **Reference other aggregates by ID only** (`customerId: CustomerId`),
   never by object reference.
4. **One aggregate per transaction.** Changes to other aggregates
   happen through domain events (eventual consistency) or are
   coordinated outside the domain.
5. **All changes go through the root.** Internal entities are not
   modifiable from outside; collections are exposed read-only.
6. **Creation through factories** (companion functions or factory
   objects) that enforce creation invariants.
7. **Expected business failures are values**, not exceptions: return a
   `Result`/sealed outcome with domain-named errors. Exceptions are for
   programming errors (violated preconditions).

Use the aggregate design canvas (template 8.3) to decide boundaries.

### 3.4 Domain events
Something that happened in the domain that domain experts care about.
- Named in the past tense in the ubiquitous language: `DiscountApplied`,
  `OrderPlaced`, `PaymentDeclined`.
- Immutable; carry IDs and the minimal facts needed, plus when it happened.
- Raised by aggregates as a result of state changes; collected and
  published after the change is persisted (publication mechanics are
  outside the domain).
- Used to trigger reactions in other aggregates or contexts without
  coupling them.

```kotlin
sealed interface DomainEvent { val occurredAt: Instant }
data class DiscountApplied(val orderId: OrderId, val code: DiscountCode, override val occurredAt: Instant) : DomainEvent
```

### 3.5 Domain services
Stateless operations that express a domain concept but do not naturally
belong to a single entity or value object, typically because they span
several aggregates or need a domain policy.
- Named as domain verbs/concepts (`DiscountEligibilityPolicy`,
  `ShippingCostCalculator`), not `OrderService` dumping grounds.
- Pure domain logic: no I/O, no frameworks. Dependencies are domain
  types or domain-defined interfaces.
- Prefer putting behaviour on aggregates and value objects first; use a
  domain service only when that would be unnatural.

### 3.6 Repositories (interfaces only)
- One repository per aggregate root, defined in the application in domain
  language: `interface OrderRepository { suspend fun byId(id: OrderId): Order?; suspend fun save(order: Order) }`.
- Collection-like semantics; methods express domain queries
  (`openOrdersOf(customerId)`), not generic `query(sql)`.
- Return and accept whole aggregates, never parts of them or DTOs.
- Implementation and persistence technology are outside the domain.

### 3.7 Specifications and policies
- **Specification**: a named, reusable business predicate
  (`DiscountIsApplicable.isSatisfiedBy(order, discount)`). Use when a
  rule is reused, combined, or important enough to name.
- **Policy**: a named, swappable business rule or strategy
  (`RoundingPolicy`, `LoyaltyDiscountPolicy`). Use when rules vary by
  configuration, market or time.

### 3.8 Other domain-facing ports
When the domain needs something external (current time, ID generation,
exchange rates), define an interface in domain terms (`Clock`,
`OrderIdGenerator`, `ExchangeRates`) and pass it in. Never call system
time or randomness directly inside domain objects; take `now: Instant`
or a `Clock` as input so behaviour is deterministic.

---

## 4. Modeling process

Use this sequence for a new area or a new requirement:

1. **Collect language.** From requirements, acceptance criteria and
   examples, list nouns (candidate concepts), verbs (candidate
   operations) and past-tense facts (candidate events). Update the glossary.
2. **Find events and commands.** Lightweight event storming: list
   domain events in time order; for each, the command that causes it,
   the actor, and the rules that must hold.
3. **Locate rules.** For each rule, ask: what data must be consistent
   *at the same moment* to enforce it? That set suggests the aggregate.
4. **Draw boundaries.** Group into aggregates (small, invariant-driven)
   and check bounded-context boundaries (term meaning, ownership).
5. **Choose building blocks.** Value objects first, then entities, then
   domain services, specifications and policies only where needed.
6. **Name failures.** Every rule that can be broken gets a named domain
   error (`DiscountExpired`, `OrderNotOpen`).
7. **Validate with examples.** Walk every concrete example or scenario
   through the model: which command, which aggregate method, which
   invariant checks, which event, which resulting state. If an example
   cannot be expressed cleanly, the model is wrong or incomplete.
8. **Refine continuously.** When new examples break the model or
   language shifts, refactor the model rather than patching around it.

For changes to an existing model, start at step 7 with the new examples,
then adjust only what they require.

---

## 5. Placement contract (what DDD requires from the rest of the system)

DDD does not dictate the full architecture, but the domain model requires:
- **No dependencies outward.** Domain code has no references to UI,
  persistence, network, platform or framework types (no Android, no ORM
  annotations, no serialization annotations).
- **Translation at the edges.** External and persistence representations
  are mapped to and from domain types outside the domain.
- **Orchestration outside the domain.** Loading aggregates, calling
  their methods, saving them and publishing events is done by
  coordinating code outside the domain model; the domain only decides.

How these are organised into layers and modules is defined by the
project's architecture skill.

---

## 6. Review checklist

Language
- [ ] Names match the glossary and the business; no generic technical names.
- [ ] No term used with two meanings in one context.

Model
- [ ] No anemic model: rules live in domain objects, not in callers.
- [ ] Concepts with rules or units are value objects, not primitives.
- [ ] Typed IDs everywhere.
- [ ] No public setters; state changes are intention-revealing operations.

Aggregates
- [ ] Each aggregate protects identifiable invariants.
- [ ] Small; references other aggregates by ID only.
- [ ] One aggregate modified per operation; cross-aggregate effects via events.
- [ ] Internal collections not mutable from outside.
- [ ] Creation through factories that enforce invariants.

Behaviour and errors
- [ ] Expected business failures are named domain errors returned as values.
- [ ] Domain events named in past tense, immutable, raised on state change.
- [ ] Time, IDs and randomness come in through parameters or domain ports.

Boundaries
- [ ] No framework, platform or persistence types in the domain.
- [ ] External models translated at the boundary (ACL where models differ).
- [ ] Repository interfaces per aggregate root, in domain language.

---

## 7. Anti-patterns

- **Anemic domain model**: data classes with getters/setters and all
  logic in "services".
- **God aggregate**: one aggregate holding everything "related" to a concept.
- **Object references between aggregates** instead of IDs.
- **Primitive obsession**: `String` emails, `Double` money, `Int` percentages.
- **Leaking external models**: backend DTOs or database entities used as
  domain objects.
- **Generic repositories** (`Repository<T>` with `findAll`, `query`).
- **Service dumping grounds**: `OrderService` with every operation.
- **Exceptions for business outcomes** (`throw InvalidCodeException`
  for a normal user mistake).
- **Technical names** in the model (`OrderManager`, `DiscountHelper`).
- **Shared kernel creep**: a "common" module of domain types used by
  every context.
- **Modeling the database**: aggregates shaped after tables or API payloads.

---

## 8. Output templates

### 8.1 Glossary (per bounded context)
```markdown
# <Context> glossary
| Term | Definition | Example | Avoid (synonyms) | Code name |
|---|---|---|---|---|
| Discount code | A code a customer enters to get a price reduction | "SAVE10" | coupon, promo | `DiscountCode` |
```

### 8.2 Context map
```markdown
# Context map
| Upstream | Downstream | Relationship | Contract | Notes |
|---|---|---|---|---|
| Pricing backend | Checkout | ACL | `PricingDto` -> `Money`, `Discount` | backend model differs |
```

### 8.3 Aggregate design canvas
```markdown
# Aggregate: <Name>
Context: <bounded context>   Subdomain: core | supporting | generic
## Purpose
One sentence in domain language.
## Invariants (must hold after every operation)
- ...
## Contents
- Root: ...   Entities: ...   Value objects: ...
## References to other aggregates (by ID)
- ...
## Commands -> outcomes
| Command (method) | Preconditions / rules | Success event | Failure errors |
|---|---|---|---|
## Eventual-consistency reactions
- On <Event from elsewhere> -> ...
## Open questions
```

### 8.4 Example walk-through (model validation)
```markdown
| Example | Command | Aggregate.method | Invariants checked | Event | Resulting state |
|---|---|---|---|---|---|
| Valid code SAVE10 on 100.00 | ApplyDiscount | Order.applyDiscount | open, not expired, none applied | DiscountApplied | total 90.00 |
```

---

## 9. Stop and ask when

- Domain terms in the requirement are ambiguous, or the same term is used
  with different meanings.
- A rule's consistency requirement is unclear (must it hold immediately,
  or is eventual consistency acceptable?). This decides aggregate boundaries.
- A requirement would force one aggregate to change another in the same
  operation.
- A change would alter the meaning of an existing glossary term or move
  a context boundary.
- An external system's model would have to enter the domain unchanged.
