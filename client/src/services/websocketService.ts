import { Client, IMessage } from '@stomp/stompjs';
import SockJS from 'sockjs-client';

type MessageHandler = (payload: Record<string, unknown>) => void;

let stompClient: Client | null = null;
const subscriptions = new Map<string, { id: string; handler: MessageHandler }>();

export const websocketService = {
  connect: (token: string) => {
    if (stompClient?.connected) return;

    stompClient = new Client({
      webSocketFactory: () => new SockJS('/api/v1/ws') as WebSocket,
      connectHeaders: {
        Authorization: `Bearer ${token}`,
      },
      reconnectDelay: 5000,
      heartbeatIncoming: 10000,
      heartbeatOutgoing: 10000,
      onConnect: () => {
        console.log('WebSocket connected');
        // Re-subscribe to all existing subscriptions after reconnect
        subscriptions.forEach((sub, destination) => {
          const stompSub = stompClient?.subscribe(destination, (message: IMessage) => {
            try {
              sub.handler(JSON.parse(message.body));
            } catch {
              // ignore parse errors
            }
          });
          if (stompSub) sub.id = stompSub.id;
        });
      },
      onDisconnect: () => {
        console.log('WebSocket disconnected');
      },
      onStompError: (frame) => {
        console.error('WebSocket STOMP error:', frame.headers.message);
      },
    });

    stompClient.activate();
  },

  disconnect: () => {
    if (stompClient) {
      stompClient.deactivate();
      stompClient = null;
      subscriptions.clear();
    }
  },

  subscribe: (destination: string, handler: MessageHandler): string => {
    const existing = subscriptions.get(destination);
    if (existing) return existing.id;

    let subId = '';
    if (stompClient?.connected) {
      const sub = stompClient.subscribe(destination, (message: IMessage) => {
        try {
          handler(JSON.parse(message.body));
        } catch {
          // ignore parse errors
        }
      });
      subId = sub.id;
    }

    subscriptions.set(destination, { id: subId, handler });
    return subId;
  },

  unsubscribe: (destination: string) => {
    const sub = subscriptions.get(destination);
    if (sub && stompClient?.connected) {
      stompClient.unsubscribe(sub.id);
    }
    subscriptions.delete(destination);
  },

  /**
   * Subscribe to record changes for a specific entity.
   */
  subscribeToEntity: (tenantId: number, entityId: number, handler: MessageHandler): string => {
    const dest = `/topic/tenant/${tenantId}/entity/${entityId}`;
    return websocketService.subscribe(dest, handler);
  },

  /**
   * Subscribe to comment updates for a specific record.
   */
  subscribeToComments: (
    tenantId: number,
    entityId: number,
    recordId: number,
    handler: MessageHandler
  ): string => {
    const dest = `/topic/tenant/${tenantId}/entity/${entityId}/record/${recordId}/comments`;
    return websocketService.subscribe(dest, handler);
  },

  /**
   * Subscribe to personal notifications.
   */
  subscribeToNotifications: (userId: number, handler: MessageHandler): string => {
    const dest = `/queue/user/${userId}/notifications`;
    return websocketService.subscribe(dest, handler);
  },

  isConnected: () => stompClient?.connected ?? false,
};
