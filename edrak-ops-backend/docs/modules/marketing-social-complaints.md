# Marketing, Social, Complaints Modules

## Purpose

Manage campaigns, social accounts, posts, insights, comments, customer complaints, and compensations.

## Main Entities

- MarketingCampaign
- CampaignMetric
- SocialAccount
- SocialPost
- SocialComment
- SocialInsight
- ComplaintCategory
- Complaint
- CompensationRecord

## Access Policy

Marketing, social, and complaint actions require brand scope and appropriate manager permissions for publishing, budget changes, compensation, and resolution.

## Rules

Social tokens must never be returned through API responses or logs.
