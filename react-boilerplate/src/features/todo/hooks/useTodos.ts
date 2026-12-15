import { useCallback } from 'react';
import { useMutation, useQuery, useQueryClient, type QueryClient, type QueryKey } from '@tanstack/react-query';
import { todoKeys } from '@/shared/apis/queryKeys';
import { deleteTodo, getTodos, patchTodoComplete, patchTodoImage, postTodo } from '@/features/todo/apis/todoApi';
import { getPresignedUrl, uploadToPresignedUrl } from '@/shared/apis/fileApi';
import type { CreateTodoRequest, TodoListParams } from '@/features/todo/types/todo';

/**
 * 변경 후 목록을 새로 받는다.
 * 목록을 처음 받는 중에 변경하면 React Query 는 다시 조회하지 않고 진행 중인 요청 결과(변경 전 상태)를 그대로 쓴다.
 * 진행 중인 조회를 먼저 취소해야 변경 뒤의 목록을 받는다.
 */
const refreshList = async (queryClient: QueryClient, queryKey: QueryKey) => {
  await queryClient.cancelQueries({ queryKey });
  await queryClient.invalidateQueries({ queryKey });
};

export const useTodos = (params: TodoListParams) =>
  useQuery({
    queryKey: todoKeys.list(params).queryKey,
    queryFn: () => getTodos(params),
    select: (data) => data.data,
  });

export const useCreateTodo = (params: TodoListParams) => {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (data: CreateTodoRequest) => postTodo(data),
    onSuccess: () => refreshList(queryClient, todoKeys.list(params).queryKey),
  });
};

export const useCompleteTodo = (params: TodoListParams) => {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (id: number) => patchTodoComplete(id),
    onSuccess: () => refreshList(queryClient, todoKeys.list(params).queryKey),
  });
};

export const useDeleteTodo = (params: TodoListParams) => {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (id: number) => deleteTodo(id),
    onSuccess: () => refreshList(queryClient, todoKeys.list(params).queryKey),
  });
};

export const useUploadTodoImage = (params: TodoListParams) => {
  const queryClient = useQueryClient();
  const queryKey = todoKeys.list(params).queryKey;

  return useCallback(
    async (todoId: number, file: File) => {
      const { data } = await getPresignedUrl(file.name, file.type);
      await uploadToPresignedUrl(data.presignedUrl, file);
      await patchTodoImage(todoId, data.objectUrl);
      await refreshList(queryClient, queryKey);
    },
    [queryClient, queryKey],
  );
};
