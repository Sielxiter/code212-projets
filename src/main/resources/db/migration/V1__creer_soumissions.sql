CREATE TABLE soumissions (
    projet        text        NOT NULL,
    revision      integer     NOT NULL CHECK (revision > 0),
    commit_sha    char(40)    NOT NULL CHECK (commit_sha ~ '^[0-9a-f]{40}$'),
    statut        text        NOT NULL CHECK (statut IN
        ('VERIFYING', 'TO_FIX', 'VERIFIED', 'DEPLOYING', 'READY', 'DEPLOY_FAILED')),
    build         integer,
    digest        text        CHECK (digest ~ '^sha256:[0-9a-f]{64}$'),
    product_label boolean     NOT NULL DEFAULT false,
    cree_le       timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT soumission_unique UNIQUE (projet, revision),
    CONSTRAINT label_si_ready CHECK (NOT product_label OR statut = 'READY')
);
