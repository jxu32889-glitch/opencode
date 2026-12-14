#!/usr/bin/env node
// Quick e2e test for the scientific calculator web UI.
// Uses Playwright to simulate user clicks and keyboard input.

import { chromium } from 'playwright';

(async () => {
  const browser = await chromium.launch({ headless: true });
  const context = await browser.newContext();
  const page = await context.newPage();

  // Load the calculator UI (same as the Android WebView)
  await page.goto('file:///workspaces/opencode/apps/scientific-calculator/android/assets/index.html');

  // Helper to get display text
  const getDisplay = () => page.textContent('.expr');
  const getPreview = () => page.textContent('.preview');
  const getHistory = () => page.textContent('.history');

  // Test basic arithmetic
  await page.click('.key[data-ins="3"]');
  await page.click('.key[data-ins="+"]');
  await page.click('.key[data-ins="5"]');
  await page.click('.key[data-act="equals"]');
  await page.waitForTimeout(100);
  if (await getDisplay() !== '8') {
    throw new Error(`Expected 8, got ${await getDisplay()}`);
  }

  // Test functions
  await page.click('.key[data-act="clear"]');
  await page.click('.key[data-ins="3"]');
  await page.click('.key[data-ins="^"]');
  await page.click('.key[data-ins="2"]');
  await page.click('.key[data-act="equals"]');
  await page.waitForTimeout(100);
  if (await getDisplay() !== '9') {
    throw new Error(`Expected 9, got ${await getDisplay()}`);
  }

  // Test trig (DEG mode)
  await page.click('.key[data-act="clear"]');
  await page.click('.key[data-ins="sin("]');
  await page.click('.key[data-ins="3"]');
  await page.click('.key[data-ins="0"]');
  await page.click('.key[data-act="equals"]');
  await page.waitForTimeout(100);
  const sin30 = await getDisplay();
  if (!sin30.includes('0.5')) {
    throw new Error(`Expected sin(30) ≈ 0.5, got ${sin30}`);
  }

  // Test percent
  await page.click('.key[data-act="clear"]');
  await page.click('.key[data-ins="5"]');
  await page.click('.key[data-ins="0"]');
  await page.click('.key[data-ins="%"]');
  await page.click('.key[data-act="equals"]');
  await page.waitForTimeout(100);
  if (await getDisplay() !== '0.5') {
    throw new Error(`Expected 50% = 0.5, got ${await getDisplay()}`);
  }

  // Test keyboard input
  await page.keyboard.type('2*3+4');
  await page.keyboard.press('Enter');
  await page.waitForTimeout(100);
  if (await getDisplay() !== '10') {
    throw new Error(`Expected 10, got ${await getDisplay()}`);
  }

  console.log('✅ All calculator tests passed!');
  await browser.close();
})();