import { renderHook, waitFor, act } from '@testing-library/react';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { createElement } from 'react';
import { http, HttpResponse, delay } from 'msw';
import { env } from '@/app/config/env';
import { server } from '@/mocks/server';
import { useTodos, useCreateTodo, useCompleteTodo, useDeleteTodo, useUploadTodoImage } from './useTodos';
import type { TodoListParams } from '@/features/todo/types/todo';

const defaultParams: TodoListParams = { page: 0, size: 10, status: 'all', sort: 'id' };

const createWrapper = () => {
  const queryClient = new QueryClient({
    defaultOptions: { queries: { retry: false } },
  });
  const wrapper = ({ children }: { children: React.ReactNode }) => createElement(QueryClientProvider, { client: queryClient }, children);
  return { queryClient, wrapper };
};

describe('useTodos', () => {
  it('할 일 목록을 페이지 응답으로 반환한다', async () => {
    const { wrapper } = createWrapper();
    const { result } = renderHook(() => useTodos(defaultParams), { wrapper });

    await waitFor(() => expect(result.current.isSuccess).toBe(true));

    expect(result.current.data?.content).toHaveLength(2);
    expect(result.current.data?.page).toBe(0);
    expect(result.current.data?.totalElements).toBe(2);
  });

  it('completed 필터로 완료된 항목만 반환한다', async () => {
    const { wrapper } = createWrapper();
    const params: TodoListParams = { page: 0, size: 10, status: 'completed', sort: 'id' };
    const { result } = renderHook(() => useTodos(params), { wrapper });

    await waitFor(() => expect(result.current.isSuccess).toBe(true));

    expect(result.current.data?.content.every((t) => t.completed)).toBe(true);
  });

  it('incomplete 필터로 미완료 항목만 반환한다', async () => {
    const { wrapper } = createWrapper();
    const params: TodoListParams = { page: 0, size: 10, status: 'incomplete', sort: 'id' };
    const { result } = renderHook(() => useTodos(params), { wrapper });

    await waitFor(() => expect(result.current.isSuccess).toBe(true));

    expect(result.current.data?.content.every((t) => !t.completed)).toBe(true);
  });
});

describe('useCreateTodo', () => {
  it('할 일 추가 성공 시 쿼리를 무효화한다', async () => {
    const { queryClient, wrapper } = createWrapper();
    const invalidateSpy = vi.spyOn(queryClient, 'invalidateQueries');

    const { result } = renderHook(() => useCreateTodo(defaultParams), { wrapper });

    result.current.mutate({ title: '새 할 일' });

    await waitFor(() => expect(result.current.isSuccess).toBe(true));
    expect(invalidateSpy).toHaveBeenCalled();
  });
});

describe('useCompleteTodo', () => {
  it('완료 처리 성공 시 쿼리를 무효화한다', async () => {
    const { queryClient, wrapper } = createWrapper();
    const invalidateSpy = vi.spyOn(queryClient, 'invalidateQueries');

    const { result } = renderHook(() => useCompleteTodo(defaultParams), { wrapper });

    result.current.mutate(2);

    await waitFor(() => expect(result.current.isSuccess).toBe(true));
    expect(invalidateSpy).toHaveBeenCalled();
  });
});

describe('useDeleteTodo', () => {
  it('삭제 성공 시 쿼리를 무효화한다', async () => {
    const { queryClient, wrapper } = createWrapper();
    const invalidateSpy = vi.spyOn(queryClient, 'invalidateQueries');

    const { result } = renderHook(() => useDeleteTodo(defaultParams), { wrapper });

    result.current.mutate(1);

    await waitFor(() => expect(result.current.isSuccess).toBe(true));
    expect(invalidateSpy).toHaveBeenCalled();
  });
});

describe('useUploadTodoImage', () => {
  it('이미지 업로드 성공 시 쿼리를 무효화한다', async () => {
    const { queryClient, wrapper } = createWrapper();
    const invalidateSpy = vi.spyOn(queryClient, 'invalidateQueries');

    const { result } = renderHook(() => useUploadTodoImage(defaultParams), { wrapper });

    const mockFile = new File(['content'], 'image.png', { type: 'image/png' });

    await act(async () => {
      await result.current(2, mockFile);
    });

    expect(invalidateSpy).toHaveBeenCalled();
  });
});

describe('목록을 처음 받는 중에 변경한 경우', () => {
  it('진행 중인 조회 결과 대신 변경 뒤의 목록을 다시 받는다', async () => {
    const BASE = env.VITE_API_BASE_URL;
    const todos = [{ id: 1, title: '기존', completed: false }];
    let gets = 0;
    server.use(
      http.get(`${BASE}/todos`, async () => {
        gets += 1;
        const snapshot = [...todos]; // 요청을 받은 시점의 DB 상태
        await delay(200);
        return HttpResponse.json({
          statusCode: 'OK',
          message: '',
          data: { content: snapshot, page: 0, size: 10, totalElements: snapshot.length, totalPages: 1, last: true },
        });
      }),
      http.post(`${BASE}/todos`, () => {
        todos.unshift({ id: 2, title: '새 할 일', completed: false });
        return HttpResponse.json({ statusCode: 'OK', message: '', data: todos[0] });
      }),
    );
    const { wrapper } = createWrapper();
    const { result } = renderHook(() => ({ list: useTodos(defaultParams), create: useCreateTodo(defaultParams) }), { wrapper });

    // 첫 조회가 끝나기 전에 추가
    await act(async () => {
      await new Promise((resolve) => setTimeout(resolve, 20));
      await result.current.create.mutateAsync({ title: '새 할 일' });
    });

    await waitFor(() => expect(result.current.list.data?.content.map((t) => t.title)).toEqual(['새 할 일', '기존']));
    expect(gets).toBe(2);
  });
});
