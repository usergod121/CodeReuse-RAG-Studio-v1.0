export type AppConfig = {
  useMockData: boolean;
  apiBaseUrl: string;
};

const normalizedFlag = process.env.NEXT_PUBLIC_USE_MOCK_DATA?.trim().toLowerCase();

export const appConfig: AppConfig = {
  useMockData: normalizedFlag === "true",
  apiBaseUrl: process.env.NEXT_PUBLIC_API_BASE_URL?.trim() || "http://127.0.0.1:8123/api/v1",
};
