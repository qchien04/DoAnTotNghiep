import { create } from 'zustand';

export type FloatingChatTab = 'chat' | 'manage';

interface FloatingChatState {
  isListOpen: boolean;
  activePostId: string | number | null;
  activePostTitle: string;
  activeTab: FloatingChatTab;

  toggleList: () => void;
  openList: () => void;
  closeList: () => void;
  openChat: (postId: string | number, postTitle?: string, tab?: FloatingChatTab) => void;
  setActiveTab: (tab: FloatingChatTab) => void;
  closeChat: () => void;
  reset: () => void;
}

export const useFloatingChatStore = create<FloatingChatState>((set) => ({
  isListOpen: false,
  activePostId: null,
  activePostTitle: '',
  activeTab: 'chat',

  toggleList: () =>
    set((state) => ({
      isListOpen: !state.isListOpen,
    })),

  openList: () => set({ isListOpen: true }),
  closeList: () => set({ isListOpen: false }),

  openChat: (postId, postTitle, tab = 'chat') =>
    set({
      activePostId: postId,
      activePostTitle: postTitle || 'Nhóm ở ghép',
      activeTab: tab,
    }),

  setActiveTab: (tab) => set({ activeTab: tab }),

  closeChat: () =>
    set({
      activePostId: null,
      activePostTitle: '',
      activeTab: 'chat',
    }),

  reset: () =>
    set({
      isListOpen: false,
      activePostId: null,
      activePostTitle: '',
      activeTab: 'chat',
    }),
}));
