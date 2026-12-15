import { test, expect, type Page } from '@playwright/test';

const login = async (page: Page, email: string, password: string) => {
  await page.goto('/');
  await page.fill('input[type="email"]', email);
  await page.fill('input[type="password"]', password);
  await page.click('button[type="submit"]');
};

test.describe('인증 E2E', () => {
  test('비밀번호가 틀리면 오류 문구를 보여 주고 로그인 화면에 머문다', async ({ page }) => {
    await login(page, 'test@example.com', 'wrong-password');

    await expect(page.getByText('이메일 또는 비밀번호가 올바르지 않습니다.')).toBeVisible();
    await expect(page).toHaveURL('/');
  });

  test('로그인하지 않고 보호된 화면에 들어가면 로그인 화면으로 돌아간다', async ({ page }) => {
    await page.goto('/todos');

    await expect(page).toHaveURL('/');
    await expect(page.locator('input[type="email"]')).toBeVisible();
  });

  test('토큰은 localStorage 에 저장하지 않는다', async ({ page }) => {
    await login(page, 'test@example.com', 'password1');
    await expect(page).toHaveURL('/todos');

    const persisted = await page.evaluate(() => localStorage.getItem('user-store') ?? '');
    expect(persisted).toContain('test@example.com');
    expect(persisted).not.toMatch(/token/i);
  });

  test('새로고침해도 로그인 상태가 유지된다', async ({ page }) => {
    await login(page, 'test@example.com', 'password1');
    await expect(page).toHaveURL('/todos');

    await page.reload();

    await expect(page).toHaveURL('/todos');
    await expect(page.getByText('할 일 목록')).toBeVisible();
    await expect(page.locator('li')).not.toHaveCount(0);
  });

  test('로그아웃하면 로그인 화면으로 가고, 새로고침해도 세션이 복원되지 않는다', async ({ page }) => {
    await login(page, 'test@example.com', 'password1');
    await expect(page).toHaveURL('/todos');

    await page.getByRole('button', { name: '로그아웃' }).click();
    await expect(page).toHaveURL('/');

    await page.goto('/todos');
    await expect(page).toHaveURL('/');
  });

  test('일반 사용자는 관리자 메뉴가 보이지 않고 /admin 에 들어갈 수 없다', async ({ page }) => {
    await login(page, 'test@example.com', 'password1');
    await expect(page).toHaveURL('/todos');

    await expect(page.getByRole('navigation', { name: '주 메뉴' }).getByRole('link', { name: '관리자' })).toHaveCount(0);

    await page.goto('/admin');
    await expect(page).toHaveURL('/home');
  });

  test('관리자는 관리자 메뉴로 관리자 페이지에 들어갈 수 있다', async ({ page }) => {
    await login(page, 'admin@example.com', 'admin1234');
    await expect(page).toHaveURL('/todos');

    await page.getByRole('navigation', { name: '주 메뉴' }).getByRole('link', { name: '관리자' }).click();

    await expect(page).toHaveURL('/admin');
    await expect(page.getByRole('heading', { name: '관리자 페이지' })).toBeVisible();
  });
});
