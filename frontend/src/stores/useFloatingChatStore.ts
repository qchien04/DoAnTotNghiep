import { create } from 'zustand';
import { useChatStore } from '@/features/chat/useChatStore';

export type FloatingChatTab = 'chat' | 'manage';

interface FloatingChatState {
  isListOpen: boolean;
  isWindowOpen: boolean;
  activeTab: FloatingChatTab;
  draftText: string;

  toggleList: () => void;
  openList: () => void;
  closeList: () => void;
  openConversation: (conversationId: number, tab?: FloatingChatTab) => void;
  openDirectChat: (targetUserId: number, initialDraft?: string) => Promise<void>;
  openChat: (postId: string | number, _postTitle?: string, tab?: FloatingChatTab) => Promise<void>;
  setActiveTab: (tab: FloatingChatTab) => void;
  clearDraftText: () => void;
  closeChat: () => void;
  reset: () => void;
}

export const useFloatingChatStore = create<FloatingChatState>((set) => ({
  isListOpen: false,
  isWindowOpen: false,
  activeTab: 'chat',
  draftText: '',

  toggleList: () =>
    set((state) => ({
      isListOpen: !state.isListOpen,
    })),

  openList: () => set({ isListOpen: true }),
  closeList: () => set({ isListOpen: false }),

  openConversation: (conversationId, tab = 'chat') => {
    useChatStore.getState().setActiveConversation(conversationId);
    set({
      isListOpen: true,
      isWindowOpen: true,
      activeTab: tab,
      draftText: '',
    });
  },

  openDirectChat: async (targetUserId, initialDraft = '') => {
    const conv = await useChatStore.getState().openDirectConversation(targetUserId);
    if (conv) {
      set({
        isListOpen: true,
        isWindowOpen: true,
        activeTab: 'chat',
        draftText: initialDraft,
      });
    }
  },

  openChat: async (postId, _postTitle, tab = 'chat') => {
    const conv = await useChatStore.getState().openRoommateGroupConversation(postId);
    if (conv) {
      set({
        isListOpen: true,
        isWindowOpen: true,
        activeTab: tab,
        draftText: '',
      });
    }
  },

  setActiveTab: (tab) => set({ activeTab: tab }),
  clearDraftText: () => set({ draftText: '' }),

  closeChat: () => {
    useChatStore.getState().setActiveConversation(null);
    set({
      isWindowOpen: false,
      activeTab: 'chat',
      draftText: '',
    });
  },

  reset: () => {
    useChatStore.getState().setActiveConversation(null);
    set({
      isListOpen: false,
      isWindowOpen: false,
      activeTab: 'chat',
      draftText: '',
    });
  },
}));
