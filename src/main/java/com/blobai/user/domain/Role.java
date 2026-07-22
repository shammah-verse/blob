package com.blobai.user.domain;

/**
 * Roles recognised across Blob AI.
 *
 * <p>The enum is used in two contexts:
 * <ul>
 *   <li>{@code User.role} — the platform-level role. Only {@link #SYSTEM_ADMIN}
 *       and {@link #MEMBER} are meaningful here.</li>
 *   <li>{@code OrganizationMember.role} — the role a user holds within a specific
 *       organization. Only {@link #ORGANIZATION_OWNER} and {@link #MEMBER} are
 *       meaningful here.</li>
 * </ul>
 */
public enum Role {

    /** Platform super-user with cross-tenant access. */
    SYSTEM_ADMIN,

    /** Owner of an organization; may administer its members and settings. */
    ORGANIZATION_OWNER,

    /** Standard user. */
    MEMBER
}
