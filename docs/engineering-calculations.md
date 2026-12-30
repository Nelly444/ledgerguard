# LedgerGuard Engineering Calculations

All amounts are shown in dollars here. The system stores integer cents.

## Symbols

| Symbol | Meaning |
|---|---|
| A | Available balance |
| B | Posted balance |
| H | Total active holds |
| T | Requested amount |

## 1. Available balance

`A = B - H`. Approve only if `T <= A`.

Given B = $500, H = $100, T = $250:

```
A     = 500 - 100 = 400
250  <= 400        -> APPROVED
H_new = 100 + 250 = 350
A_new = 500 - 350 = 150
```

If the authorization is then reversed:

```
H = 350 - 250 = 100
A = 500 - 100 = 400
```

The account returns to its earlier state.

## 2. Boundary cases

Given A = $400.00:

| Request | Check | Decision |
|---|---|---|
| $399.99 | 39999 <= 40000 | APPROVED |
| $400.00 | 40000 <= 40000 | APPROVED |
| $400.01 | 40001 > 40000 | DECLINED |

Spending the exact remaining balance is allowed. These three cases become unit tests.

## 3. Maximum concurrent approvals

Given A = $500, T = $10, and 100 requests:

```
N_max    = floor(500 / 10) = 50
Declined = 100 - 50        = 50
H_final  = 50 * 10         = 500
A_final  = 500 - 500       = 0
```

If no concurrency control existed and all 100 requests read $500 first:

```
Approved  = 100
H         = 100 * 10   = 1000
Overspend = 1000 - 500 = 500
```

## 4. Race condition

Given A = $100 and two $80 requests:

| Step | Request A | Request B |
|---|---|---|
| 1 | Reads $100 | |
| 2 | | Reads $100 |
| 3 | 80 <= 100, approves | |
| 4 | | 80 <= 100, approves |

Total approved is $160, which is $60 more than the account has.

With a row lock, B waits. After A commits, B reads $20. Since 80 > 20, B is declined.

## 5. Duplicate requests

Test D sends 100 requests with 20% duplicates. Each is $10 and the account has $500.

```
Duplicates             = 100 * 0.20 = 20
Unique requests        = 100 - 20   = 80
Approved records       = 50
Declined records       = 80 - 50    = 30
Total authorization records = 80
Total ledger entries        = 80
```

The 20 duplicates return an earlier decision. They add no records.

## 6. Why not `double`

`double` is a binary format. It cannot store 0.10 exactly.

```
0.1 + 0.2 = 0.30000000000000004
```

Integer cents avoid this: `10 + 20 = 30`. A Java `long` holds up to 9,223,372,036,854,775,807 cents, which is about $92 quadrillion.

## 7. Little's Law

`L = lambda * W`

Given 40 requests per second and 0.25 seconds average response time:

```
L = 40 * 0.25 = 10 requests in progress on average
```

Rearranged for load tests, where L is the number of users sending requests back to back:

```
lambda = L / W
100 users, 0.25 s average -> 100 / 0.25 = 400 requests/second
```

## 8. Limit for one busy account

With row locking, requests for one account run one at a time. If each transaction holds the lock for `t` seconds:

```
Maximum throughput for one account = 1 / t
```

Assume t = 5 ms. This is an example value to be replaced by a measurement in Week 4.

```
Maximum throughput = 1 / 0.005   = 200 requests/second
Time for 100 requests = 100 * 0.005 = 0.5 seconds
```

So shorter transactions directly raise the limit. Requests for different accounts do not wait for each other's row locks.
