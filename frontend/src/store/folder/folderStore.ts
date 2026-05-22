import { create } from 'zustand';
import { createFolder, deleteFolderById, fetchFolders, updateFolder } from '../../service/folderApi';

export interface Folder {
  client_id: number;
  name: string;
  age?: number;
  gender?: string;
  totalSessions?: number;
  lastSession?: string;
}

export interface NewClientPayload {
  name: string;
  age?: number;
  gender?: string;
}

export interface FolderState {
  folders: Folder[];
  isLoading: boolean;
  error: string | null;
  fetchFolders: () => Promise<void>;
  addFolder: (payload: NewClientPayload) => Promise<Folder>;
  updateFolder: (clientId: number, payload: NewClientPayload) => Promise<Folder>;
  deleteFolder: (clientId: number) => Promise<void>;
}

export const useFolderStore = create<FolderState>((set) => ({
  folders: [],
  isLoading: false,
  error: null,

  fetchFolders: async () => {
    set({ isLoading: true, error: null });
    try {
      const data = await fetchFolders();
      set({ folders: data, isLoading: false });
    } catch (error: any) {
      set({ error: error.message, isLoading: false });
    }
  },

  addFolder: async (payload) => {
    set({ isLoading: true, error: null });
    try {
      const newFolder = await createFolder(payload);
      set((state) => ({
        folders: [...state.folders, newFolder],
        isLoading: false
      }));
      return newFolder;
    } catch (error: any) {
      set({ error: error.message, isLoading: false });
      throw error;
    }
  },

  updateFolder: async (clientId, payload) => {
    set({ isLoading: true, error: null });
    try {
      const updatedFolder = await updateFolder(clientId, payload);
      set((state) => ({
        folders: state.folders.map((f) => (f.client_id === clientId ? updatedFolder : f)),
        isLoading: false
      }));
      return updatedFolder;
    } catch (error: any) {
      set({ error: error.message, isLoading: false });
      throw error;
    }
  },

  deleteFolder: async (clientId) => {
    set({ isLoading: true, error: null });
    try {
      await deleteFolderById(clientId);
      set((state) => ({
        folders: state.folders.filter((f) => f.client_id !== clientId),
        isLoading: false
      }));
    } catch (error: any) {
      set({ error: error.message, isLoading: false });
      throw error;
    }
  },
}));
