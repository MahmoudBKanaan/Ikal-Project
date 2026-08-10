# Third-Party Script, SDK, and Data-Flow Register

Status: DRAFT — security/privacy review required  
Date: 2026-07-30  
Owner role: Security/privacy lead (person unassigned)  
Reviewer role: IFM technical lead (person unassigned)

No production browser analytics, error-monitoring, session-replay, advertising, chat,
payment, map, CAPTCHA, messaging, storage, or malware-scanning SDK is approved by this
register. Absence from the register means prohibited, not implicitly approved.

| Package/system                             | Runtime location            | Data accessible/sent                                                                         | Network destination                                     | Current disposition                                                         |
| ------------------------------------------ | --------------------------- | -------------------------------------------------------------------------------------------- | ------------------------------------------------------- | --------------------------------------------------------------------------- |
| React / React DOM                          | Browser application bundle  | Rendered application state in-process; no vendor network transport supplied by the libraries | None                                                    | Required framework; pinned                                                  |
| TanStack Query                             | Browser application bundle  | API response/cache state in memory                                                           | Only through the application's configured API transport | Required server-state library; persistence prohibited for sensitive domains |
| Zustand                                    | Browser application bundle  | Safe application preferences/navigation/flag state in memory                                 | None                                                    | Required small UI-state library; sensitive state prohibited                 |
| MSW                                        | Local development/test only | Synthetic fixtures and mocked requests                                                       | Local service worker only                               | Excluded from staging/production public assets by build configuration       |
| Vite runtime/build packages                | Build/development only      | Source and build metadata                                                                    | Package registry during controlled install              | Not shipped as an application SDK                                           |
| Playwright/Axe/Storybook/testing libraries | Development/CI only         | Synthetic test pages/results                                                                 | CI/report destinations when configured                  | Must not enter the production application bundle                            |
| OpenAPI tooling                            | Development/CI only         | Approved API schemas                                                                         | Staging OpenAPI origin only during authorized retrieval | Must not receive credentials in logs/artifacts                              |
| Production monitoring/analytics SDK        | Browser                     | Not approved                                                                                 | Not approved                                            | BLOCKED by P0D-015/OBS-001/OBS-005                                          |
| Object storage/malware scanner             | Backend/provider            | Private file content and minimal metadata under approved policy                              | Not approved                                            | BLOCKED by P0D-018/BKG-024                                                  |
| WhatsApp/SMS/email/notification provider   | Backend/provider            | Minimal destination/template/delivery metadata under approved policy                         | Not approved                                            | BLOCKED by P0D-018/BKG-025                                                  |
| CAPTCHA provider                           | Browser/backend as approved | Not approved                                                                                 | Not approved                                            | BLOCKED by P0D-018                                                          |

## Approval requirements for a new browser script or SDK

- documented purpose, owner, vendor, package/version and alternatives;
- exact fields/events, data subjects, destinations, subprocessors, residency,
  retention, deletion, consent/legal basis and user controls;
- proof passwords, OTPs, tokens, signed URLs, addresses, complaint/CV/employee/
  applicant content and sensitive identifiers are excluded;
- CSP origin changes, SRI/self-hosting assessment, permissions requested, cookie/
  storage behavior, network endpoints and failure/disable behavior;
- dependency/license/vulnerability review, privacy/security approval, test evidence,
  incident contacts and emergency kill switch;
- change record and review deadline. No undocumented waiver is allowed.
