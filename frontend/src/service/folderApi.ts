// folder.js — Mock + 실제 서버 버전 통합

const USE_MOCK = false;   // MSW가 mock을 처리하므로 항상 false

const BASE_URL = "http://localhost:8080";

// -----------------------------
// 실제 서버 API 영역 (Real)

import { useAuthStore } from "../store/auth/authStore";

function getAuthHeaders() {
  const { accessToken } = useAuthStore.getState();
  return {
    "Authorization": `Bearer ${accessToken}`,
    "Content-Type": "application/x-www-form-urlencoded",
  };
}

// 내담자 목록 (Real)
async function realFetchFolders() {
  const res = await fetch(`${BASE_URL}/client`, {
    method: "GET",
    headers: getAuthHeaders(),
  });

  if (!res.ok) throw new Error("Failed to fetch folders");

  return res.json();
}

// 내담자 추가 (Real)
async function realCreateFolder(payload: { name: string; age?: number; gender?: string }): Promise<any> {
  const formData = new URLSearchParams();
  formData.append("name", payload.name);
  if (payload.age !== undefined) formData.append("age", String(payload.age));
  if (payload.gender) formData.append("gender", payload.gender);

  const res = await fetch(`${BASE_URL}/client`, {
    method: "POST",
    headers: getAuthHeaders(),
    body: formData,
  });

  if (!res.ok) throw new Error("Failed to create folder");

  return res.json();
}

// 내담자 수정 (Real)
async function realUpdateFolder(clientId: number | string, payload: { name: string; age?: number; gender?: string }): Promise<any> {
  const formData = new URLSearchParams();
  formData.append("name", payload.name);
  if (payload.age !== undefined) formData.append("age", String(payload.age));
  if (payload.gender) formData.append("gender", payload.gender);

  const res = await fetch(`${BASE_URL}/client/${clientId}`, {
    method: "PUT",
    headers: getAuthHeaders(),
    body: formData,
  });

  if (!res.ok) throw new Error("Failed to update folder");

  return res.json();
}

// 내담자 삭제 (Real)
async function realDeleteFolderById(clientId: number | string): Promise<boolean> {
  const res = await fetch(`${BASE_URL}/client/${clientId}`, {
    method: "DELETE",
    headers: getAuthHeaders(),
  });

  if (!res.ok) throw new Error("Failed to delete folder");

  return true;
}

// -----------------------------
// 최종 export (Mock / Real 선택)

export const fetchFolders = USE_MOCK ? mockFetchFolders : realFetchFolders;
export const createFolder = USE_MOCK ? mockCreateFolder : realCreateFolder;
export const updateFolder = USE_MOCK ? mockUpdateFolder : realUpdateFolder;
export const deleteFolderById = USE_MOCK ? mockDeleteFolderById : realDeleteFolderById;


// -----------------------------
// MOCK 데이터 영역

let mockFolders = [
  { client_id: 1, name: "수업" },
  { client_id: 2, name: "동아리" },
  { client_id: 3, name: "인턴" },
];

async function mockFetchFolders() {
  return Promise.resolve([...mockFolders]);
}

async function mockCreateFolder(payload: { name: string; age?: number; gender?: string }): Promise<any> {
  const maxId = mockFolders.length > 0
    ? Math.max(...mockFolders.map(f => f.client_id))
    : 0;

  const newFolder = { client_id: maxId + 1, name: payload.name };
  mockFolders = [newFolder, ...mockFolders];

  return Promise.resolve(newFolder);
}

async function mockUpdateFolder(clientId: number | string, payload: { name: string; age?: number; gender?: string }): Promise<any> {
  mockFolders = mockFolders.map(f =>
    f.client_id === Number(clientId) ? { ...f, ...payload } : f
  );
  return Promise.resolve(mockFolders.find(f => f.client_id === Number(clientId)));
}

async function mockDeleteFolderById(clientId: number | string): Promise<boolean> {
  mockFolders = mockFolders.filter(f => f.client_id !== Number(clientId));
  return Promise.resolve(true);
}
