
import axios, { type AxiosError, type AxiosInstance, type AxiosResponse, type InternalAxiosRequestConfig } from 'axios';
import { message } from 'antd';
import type { Result } from '@/types/common';
import type { LoginResponse } from '@/types/auth';
import { useAuthStore } from '@/store/auth';

const service: AxiosInstance = axios.create({
  baseURL: '/api',
  timeout: 10000
});

let refreshPromise: Promise<LoginResponse> | null = null;

service.interceptors.request.use((config: InternalAxiosRequestConfig) => {
  const token = useAuthStore.getState().token;
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

service.interceptors.response.use(
  (resp: AxiosResponse) => resp,
  async (error: AxiosError) => {
    const originalConfig = error.config as (InternalAxiosRequestConfig & { _retry?: boolean }) | undefined;
    if (error.response?.status === 401 && originalConfig && !originalConfig._retry && originalConfig.url !== '/auth/login') {
      originalConfig._retry = true;
      const { token, setLogin, logout } = useAuthStore.getState();
      if (!token) {
        logout();
        location.href = '/login';
        return Promise.reject(error);
      }

      if (!refreshPromise) {
        refreshPromise = (async () => {
          const refreshResp = await axios.post<Result<LoginResponse>>('/api/auth/refresh', { refreshToken: token }, { timeout: 10000 });
          if (refreshResp.data.code !== 0) {
            throw new Error(refreshResp.data.message || '刷新失败');
          }
          const refreshed = refreshResp.data.data;
          if (useAuthStore.getState().token !== token) {
            throw new Error('登录状态已变更');
          }
          setLogin(refreshed);
          return refreshed;
        })().catch((e: unknown) => {
          if (useAuthStore.getState().token === token) {
            logout();
            message.error('登录已过期，请重新登录');
            location.href = '/login';
          }
          throw e;
        }).finally(() => {
          refreshPromise = null;
        });
      }
      const refreshed = await refreshPromise;
      originalConfig.headers.Authorization = `Bearer ${refreshed.token}`;
      return service(originalConfig);
    }

    message.error((error.response?.data as { message?: string } | undefined)?.message || error.message || '网络异常');
    return Promise.reject(error);
  }
);

async function unwrap<T>(promise: Promise<AxiosResponse<Result<T>>>): Promise<T> {
  const resp = await promise;
  const data = resp.data;
  if (data.code !== 0) {
    message.error(data.message || '请求失败');
    return Promise.reject(new Error(data.message || '请求失败'));
  }
  return data.data;
}

const request = {
  get<T>(url: string, config?: object): Promise<T> {
    return unwrap<T>(service.get<Result<T>>(url, config));
  },
  post<T>(url: string, data?: object, config?: object): Promise<T> {
    return unwrap<T>(service.post<Result<T>>(url, data, config));
  },
  put<T>(url: string, data?: object, config?: object): Promise<T> {
    return unwrap<T>(service.put<Result<T>>(url, data, config));
  },
  delete<T>(url: string, config?: object): Promise<T> {
    return unwrap<T>(service.delete<Result<T>>(url, config));
  }
};

export default request;
