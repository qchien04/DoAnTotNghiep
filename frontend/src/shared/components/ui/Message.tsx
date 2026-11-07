import { useEffect } from 'react';
import { message as antMessage, notification as antNotification, App } from 'antd';
import type { MessageArgsProps } from 'antd';
import type { MessageInstance } from 'antd/es/message/interface';
import type { NotificationInstance } from 'antd/es/notification/interface';

// Global configuration for Roomi Toast Messages
antMessage.config({
  duration: 3,
  maxCount: 3,
  top: 72,
});

let activeMessageInstance: MessageInstance = antMessage;
let activeNotificationInstance: NotificationInstance = antNotification;

export const setAntdBridgeInstances = (msg: MessageInstance, notif: NotificationInstance) => {
  activeMessageInstance = msg;
  activeNotificationInstance = notif;
};

export const AntdAppBridge: React.FC = () => {
  const { message: appMessage, notification: appNotification } = App.useApp();
  useEffect(() => {
    setAntdBridgeInstances(appMessage, appNotification);
  }, [appMessage, appNotification]);
  return null;
};

export const message: MessageInstance = new Proxy(antMessage, {
  get(target, prop, receiver) {
    if (activeMessageInstance && prop in activeMessageInstance) {
      const value = Reflect.get(activeMessageInstance, prop, receiver);
      if (typeof value === 'function') {
        return value.bind(activeMessageInstance);
      }
      return value;
    }
    const val = Reflect.get(target, prop, receiver);
    if (typeof val === 'function') {
      return val.bind(target);
    }
    return val;
  },
});

export const notification: NotificationInstance = new Proxy(antNotification, {
  get(target, prop, receiver) {
    if (activeNotificationInstance && prop in activeNotificationInstance) {
      const value = Reflect.get(activeNotificationInstance, prop, receiver);
      if (typeof value === 'function') {
        return value.bind(activeNotificationInstance);
      }
      return value;
    }
    const val = Reflect.get(target, prop, receiver);
    if (typeof val === 'function') {
      return val.bind(target);
    }
    return val;
  },
});

export type { MessageArgsProps };
export default message;
