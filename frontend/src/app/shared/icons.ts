import {
  AuditOutline,
  CarOutline,
  CheckCircleFill,
  CloseCircleFill,
  CloseOutline,
  CreditCardOutline,
  DeleteOutline,
  EditOutline,
  HistoryOutline,
  LayoutOutline,
  LeftOutline,
  LoadingOutline,
  LoginOutline,
  LogoutOutline,
  PlusOutline,
  ReloadOutline,
  RightOutline,
  SearchOutline,
} from '@ant-design/icons-angular/icons';
import { provideNzIcons } from 'ng-zorro-antd/icon';

/** The Ant Design icons we use, built in so that none is fetched. They always stand beside words. */
export const provideIcons = () =>
  provideNzIcons([
    AuditOutline,
    CarOutline,
    CheckCircleFill,
    CloseCircleFill,
    CloseOutline,
    CreditCardOutline,
    DeleteOutline,
    EditOutline,
    HistoryOutline,
    LayoutOutline,
    LeftOutline,
    LoadingOutline,
    LoginOutline,
    LogoutOutline,
    PlusOutline,
    ReloadOutline,
    RightOutline,
    SearchOutline,
  ]);
