export const httpStates = [
    { code: "400", kind: "badRequest" },
    { code: "403", kind: "forbidden" },
    { code: "404", kind: "notFound" },
    { code: "500", kind: "serverError" },
] as const;
