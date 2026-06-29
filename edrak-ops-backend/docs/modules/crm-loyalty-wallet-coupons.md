# CRM, Loyalty, Wallet, Coupons Modules

## Purpose

Manage customers, addresses, consents, segmentation, loyalty points, wallet funds, coupons, promo codes, and referrals.

## Main Entities

- Customer
- CustomerAddress
- CustomerConsent
- Segment
- LoyaltyAccount
- LoyaltyTransaction
- WalletAccount
- WalletTransaction
- Coupon
- PromoCode
- Referral

## Access Policy

Customer actions require brand/legal entity scope. Sensitive exports require explicit permission and audit.

## Rules

Wallet and loyalty balances must be ledger-based.
