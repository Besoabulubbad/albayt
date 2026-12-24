import assert from "node:assert/strict";
import { test } from "node:test";

import { ForgetError, forgetInstall, isInstall, type ForgetDeps } from "../src/forget.ts";

const INSTALL = "0123456789abcdef0123456789abcdef";

function deps(status = 200, calls: { url: string; init: RequestInit }[] = []): ForgetDeps {
  return {
    property: "123456789",
    token: async () => "token",
    fetcher: (async (url: string | URL | Request, init?: RequestInit) => {
      calls.push({ url: String(url), init: init ?? {} });
      return new Response("{}", { status });
    }) as typeof fetch,
  };
}

test("only an install's number is one", () => {
  assert.equal(isInstall(INSTALL), true);
  assert.equal(isInstall(INSTALL.toUpperCase()), false);
  assert.equal(isInstall(INSTALL.slice(1)), false);
  assert.equal(isInstall(`${INSTALL}0`), false);
  assert.equal(isInstall("someone@example.org"), false);
  assert.equal(isInstall(42), false);
  assert.equal(isInstall(undefined), false);
});

test("asks Analytics to delete that install, and sends nothing else", async () => {
  const calls: { url: string; init: RequestInit }[] = [];
  await forgetInstall(deps(200, calls), INSTALL);
  assert.equal(calls.length, 1);
  assert.equal(calls[0].url, "https://analyticsadmin.googleapis.com/v1alpha/properties/123456789:submitUserDeletion");
  assert.equal(calls[0].init.method, "POST");
  assert.deepEqual(JSON.parse(String(calls[0].init.body)), { appInstanceId: INSTALL });
  assert.equal((calls[0].init.headers as Record<string, string>).authorization, "Bearer token");
});

test("what is not an install's number is refused before anything is asked", async () => {
  const calls: { url: string; init: RequestInit }[] = [];
  await assert.rejects(forgetInstall(deps(200, calls), "not a number"), (e: unknown) => e instanceof ForgetError && e.status === 400);
  assert.equal(calls.length, 0);
});

test("a refusal from Analytics is passed on as a failure, without the number", async () => {
  await assert.rejects(forgetInstall(deps(403), INSTALL), (e: unknown) => {
    return e instanceof ForgetError && e.status === 502 && !e.message.includes(INSTALL);
  });
});

test("without the property nothing is asked", async () => {
  const calls: { url: string; init: RequestInit }[] = [];
  const unset = { ...deps(200, calls), property: "" };
  await assert.rejects(forgetInstall(unset, INSTALL), (e: unknown) => e instanceof ForgetError && e.status === 500);
  assert.equal(calls.length, 0);
});

test("Google's own fixed codes say why it refused, and none of its free text does", async () => {
  const refusal = {
    error: {
      status: "PERMISSION_DENIED",
      message: `no access for ${INSTALL}`,
      details: [{ reason: "SERVICE_DISABLED" }, { reason: `free text ${INSTALL}` }],
    },
  };
  const refusing: ForgetDeps = {
    property: "123456789",
    token: async () => "token",
    fetcher: (async () => new Response(JSON.stringify(refusal), { status: 403 })) as typeof fetch,
  };
  await assert.rejects(forgetInstall(refusing, INSTALL), (e: unknown) => {
    return (
      e instanceof ForgetError &&
      e.message === "Analytics answered 403 PERMISSION_DENIED SERVICE_DISABLED" &&
      !e.message.includes(INSTALL)
    );
  });
});

