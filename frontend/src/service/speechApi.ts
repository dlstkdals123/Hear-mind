import axios from 'axios';
import { useAuthStore } from "../store/auth/authStore";

export const BASE_URL = "http://localhost:8080";

export async function deleteSpeech(voiceId: string | number): Promise<boolean> {
  const accessToken = useAuthStore.getState().accessToken;
  const res = await fetch(`${BASE_URL}/voice/${voiceId}`, {
    method: "DELETE",
    headers: {
      Authorization: `Bearer ${accessToken}`,
    },
    credentials: "include",
  });

  if (!res.ok) {
    throw new Error("Failed to delete speech");
  }

  return true;
}

export async function uploadSpeech(formData: FormData, onUploadProgress?: (progress: number) => void): Promise<any> {
  const accessToken = useAuthStore.getState().accessToken;

  const res = await axios.post(`${BASE_URL}/voice/analyze`, formData, {
    headers: {
      Authorization: `Bearer ${accessToken}`,
      "Content-Type": "multipart/form-data",
    },
    onUploadProgress: (progressEvent: any) => {
      if (onUploadProgress && progressEvent.total) {
        const percentCompleted = Math.round((progressEvent.loaded * 100) / progressEvent.total);
        onUploadProgress(percentCompleted);
      }
    },
    withCredentials: true,
  });

  return res.data;
}

export async function fetchSpeechDetail(voiceId: string | number): Promise<any> {
  const accessToken = useAuthStore.getState().accessToken;

  const res = await fetch(`${BASE_URL}/voice/${voiceId}`, {
    method: "GET",
    headers: {
      Authorization: `Bearer ${accessToken}`,
    },
  });

  if (!res.ok) {
    throw new Error("Failed to fetch speech detail");
  }

  return await res.json();
}

export async function fetchSpeeches(clientId?: string | number | null): Promise<any> {
  const accessToken = useAuthStore.getState().accessToken;

  const query = clientId && clientId !== 0 && clientId !== 'all'
    ? `?client_id=${clientId}`
    : '';

  const res = await fetch(`${BASE_URL}/voice/list${query}`, {
    method: "GET",
    headers: {
      Authorization: `Bearer ${accessToken}`,
    },
  });

  if (!res.ok) {
    throw new Error("Failed to fetch speeches");
  }

  const data = await res.json();
  return data.voices;
}

export async function fetchClientReport(clientId: string | number): Promise<any> {
  const accessToken = useAuthStore.getState().accessToken;

  const res = await fetch(`${BASE_URL}/client/${clientId}/report`, {
    method: "GET",
    headers: {
      Authorization: `Bearer ${accessToken}`,
    },
  });

  if (!res.ok) {
    throw new Error("Failed to fetch client report");
  }

  return await res.json();
}
