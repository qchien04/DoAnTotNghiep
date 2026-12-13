import { message } from 'antd';

export interface PrintableContractData {
  id: number | string;
  version?: number;
  startDate?: string;
  endDate?: string;
  rentPrice?: number;
  depositAmount?: number;
  paymentCycleDay?: number;
  termsAndConditions?: string;
  room?: {
    name?: string;
    buildingName?: string;
    floor?: number;
    area?: number;
    fullAddress?: string;
  } | null;
  landlord?: {
    fullName?: string;
    phone?: string;
    email?: string;
    idCardNumber?: string;
  } | null;
  representativeTenant?: {
    tenant?: {
      fullName?: string;
      phone?: string;
      idCardNumber?: string;
      dateOfBirth?: string;
      hometown?: string;
    } | null;
    isResident?: boolean;
  } | null;
}

const escapeHtml = (val?: string | number | null): string => {
  if (val === undefined || val === null) return '';
  return String(val)
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#39;');
};

const formatDateVn = (iso?: string): string => {
  if (!iso) return '..../..../........';
  const match = /^(\d{4})-(\d{2})-(\d{2})/.exec(iso);
  if (match) {
    return `${match[3]}/${match[2]}/${match[1]}`;
  }
  return escapeHtml(iso);
};

const formatMoney = (amount?: number): string => {
  return `${Number(amount || 0).toLocaleString('vi-VN')} đồng`;
};

const DIGITS = ['không', 'một', 'hai', 'ba', 'bốn', 'năm', 'sáu', 'bảy', 'tám', 'chín'];
const SCALES = ['', 'nghìn', 'triệu', 'tỷ', 'nghìn tỷ'];

const readTriple = (num: number, full: boolean): string => {
  const tram = Math.floor(num / 100);
  const chuc = Math.floor((num % 100) / 10);
  const donvi = num % 10;
  let result = '';

  if (tram > 0 || full) {
    result += `${DIGITS[tram]} trăm`;
    if (chuc === 0 && donvi > 0) result += ' linh';
  }
  if (chuc > 1) {
    result += ` ${DIGITS[chuc]} mươi`;
    if (donvi === 1) result += ' mốt';
    else if (donvi === 4) result += ' tư';
    else if (donvi === 5) result += ' lăm';
    else if (donvi > 0) result += ` ${DIGITS[donvi]}`;
  } else if (chuc === 1) {
    result += ' mười';
    if (donvi === 5) result += ' lăm';
    else if (donvi > 0) result += ` ${DIGITS[donvi]}`;
  } else if (donvi > 0) {
    result += ` ${DIGITS[donvi]}`;
  }
  return result.trim();
};

const numberToVietnameseWords = (value?: number): string => {
  const num = Math.floor(Math.max(0, Number(value || 0)));
  if (num === 0) return 'Không đồng';

  const parts: number[] = [];
  let remaining = num;
  while (remaining > 0) {
    parts.push(remaining % 1000);
    remaining = Math.floor(remaining / 1000);
  }

  const words: string[] = [];
  for (let i = parts.length - 1; i >= 0; i--) {
    if (parts[i] > 0) {
      const prefix = readTriple(parts[i], i < parts.length - 1);
      words.push(`${prefix}${SCALES[i] ? ` ${SCALES[i]}` : ''}`);
    }
  }

  const joined = words.join(' ').replace(/\s+/g, ' ').trim();
  return `${joined.charAt(0).toUpperCase()}${joined.slice(1)} đồng`;
};

const sanitizeTermsHtml = (raw?: string): string => {
  if (!raw || !raw.trim()) return '';
  if (!/<\/?[a-z][\s\S]*>/i.test(raw)) {
    return raw
      .split(/\r?\n/)
      .filter((l) => l.trim().length > 0)
      .map((l) => `<p>${escapeHtml(l)}</p>`)
      .join('');
  }
  if (typeof DOMParser === 'undefined') return escapeHtml(raw);
  const allowed = new Set([
    'H1',
    'H2',
    'H3',
    'H4',
    'P',
    'BR',
    'B',
    'STRONG',
    'I',
    'EM',
    'U',
    'S',
    'UL',
    'OL',
    'LI',
    'DIV',
    'SPAN',
    'BLOCKQUOTE',
  ]);
  const doc = new DOMParser().parseFromString(raw, 'text/html');

  const clean = (node: Node): Node | null => {
    if (node.nodeType === Node.TEXT_NODE) return document.createTextNode(node.textContent || '');
    if (node.nodeType !== Node.ELEMENT_NODE) return null;
    const el = node as HTMLElement;
    const tag = el.tagName.toUpperCase();
    if (tag === 'SCRIPT' || tag === 'STYLE' || tag === 'IFRAME') return null;
    if (!allowed.has(tag)) {
      const frag = document.createDocumentFragment();
      Array.from(el.childNodes).forEach((c) => {
        const res = clean(c);
        if (res) frag.appendChild(res);
      });
      return frag;
    }
    const out = document.createElement(tag.toLowerCase());
    if (el.style.color) out.setAttribute('style', `color: ${el.style.color}`);
    Array.from(el.childNodes).forEach((c) => {
      const res = clean(c);
      if (res) out.appendChild(res);
    });
    return out;
  };

  const wrapper = document.createElement('div');
  Array.from(doc.body.childNodes).forEach((c) => {
    const res = clean(c);
    if (res) wrapper.appendChild(res);
  });
  return wrapper.innerHTML;
};

const buildStandardContractBody = (contract: PrintableContractData): string => {
  const now = new Date();
  const dayStr = String(now.getDate()).padStart(2, '0');
  const monthStr = String(now.getMonth() + 1).padStart(2, '0');
  const yearStr = now.getFullYear();

  const room = contract.room;
  const landlord = contract.landlord;
  const rep = contract.representativeTenant?.tenant;

  const addressText =
    escapeHtml(room?.fullAddress) ||
    '....................................................................................';
  const termsHtml = sanitizeTermsHtml(contract.termsAndConditions);

  const roomParts = [
    escapeHtml(room?.name) || '........',
    room?.floor ? `tại tầng ${room.floor}` : '',
    room?.area ? `diện tích ${room.area} m²` : '',
    `địa chỉ: ${addressText}`,
  ].filter(Boolean);

  return `
    <div class="doc-header">
      <div class="quoc-hieu">CỘNG HÒA XÃ HỘI CHỦ NGHĨA VIỆT NAM</div>
      <div class="tieu-ngu"><span>Độc lập - Tự do - Hạnh phúc</span></div>
      <h1 class="doc-title">HỢP ĐỒNG THUÊ PHÒNG TRỌ</h1>
    </div>

    <div class="legal-basis">
      <p><em>- Căn cứ Bộ luật Dân sự năm 2015;</em></p>
      <p><em>- Căn cứ Luật Nhà ở hiện hành và các văn bản hướng dẫn thi hành;</em></p>
      <p><em>- Căn cứ nhu cầu và sự thỏa thuận của hai bên.</em></p>
    </div>

    <p class="indent">
      Hôm nay, ngày ${dayStr} tháng ${monthStr} năm ${yearStr}, tại ${addressText}, chúng tôi gồm:
    </p>

    <div class="party-block">
      <p class="party-title">BÊN CHO THUÊ (BÊN A):</p>
      <p class="indent">Ông/Bà: <strong>${escapeHtml(landlord?.fullName) || '................................................'}</strong></p>
      <p class="indent">
        Số CCCD/CMND: ${escapeHtml(landlord?.idCardNumber) || '..............................'}
        &nbsp;&nbsp;&nbsp;&nbsp;Số điện thoại: ${escapeHtml(landlord?.phone) || '..............................'}
      </p>
    </div>

    <div class="party-block">
      <p class="party-title">BÊN THUÊ (BÊN B):</p>
      <p class="indent">
        Ông/Bà: <strong>${escapeHtml(rep?.fullName) || '................................................'}</strong>
        &nbsp;&nbsp;&nbsp;&nbsp;Ngày sinh: ${rep?.dateOfBirth ? formatDateVn(rep.dateOfBirth) : '....................'}
      </p>
      <p class="indent">
        Số CCCD/CMND: ${escapeHtml(rep?.idCardNumber) || '..............................'}
        &nbsp;&nbsp;&nbsp;&nbsp;Số điện thoại: ${escapeHtml(rep?.phone) || '..............................'}
      </p>
      <p class="indent">Nơi thường trú / Quê quán: ${escapeHtml(rep?.hometown) || '................................................................'}</p>
    </div>

    <p class="indent">Hai bên thống nhất ký kết Hợp đồng thuê phòng trọ với các điều khoản sau:</p>

    <p class="article-title">Điều 1. Đối tượng và thời hạn thuê</p>
    <p class="indent">
      1.1. Bên A đồng ý cho Bên B thuê <strong>${roomParts[0]}</strong>${roomParts.length > 1 ? `, ${roomParts.slice(1).join(', ')}` : ''}.
    </p>
    <p class="indent">
      1.2. Thời hạn thuê: Từ ngày <strong>${formatDateVn(contract.startDate)}</strong> đến hết ngày <strong>${formatDateVn(contract.endDate)}</strong>.
    </p>

    <p class="article-title">Điều 2. Giá thuê, tiền đặt cọc và thanh toán</p>
    <p class="indent">
      2.1. Giá thuê phòng: <strong>${formatMoney(contract.rentPrice)}/tháng</strong>
      <em>(Bằng chữ: ${numberToVietnameseWords(contract.rentPrice)})</em>.
    </p>
    <p class="indent">
      2.2. Tiền đặt cọc: <strong>${formatMoney(contract.depositAmount)}</strong>
      <em>(Bằng chữ: ${numberToVietnameseWords(contract.depositAmount)})</em>. Khoản tiền đặt cọc được hoàn trả cho Bên B khi chấm dứt hợp đồng sau khi đối trừ các nghĩa vụ tài chính hoặc hư hỏng tài sản (nếu có).
    </p>
    <p class="indent">
      2.3. Kỳ hạn thanh toán: Bên B thanh toán tiền thuê phòng vào <strong>ngày ${contract.paymentCycleDay || 5} hàng tháng</strong>.
    </p>

    <p class="article-title">Điều 3. Quyền, nghĩa vụ của các bên và điều khoản thỏa thuận</p>
    <p class="indent">3.1. Bên A bàn giao phòng đúng thời hạn, đảm bảo điều kiện sử dụng và phối hợp thực hiện thủ tục tạm trú theo quy định.</p>
    <p class="indent">3.2. Bên B sử dụng phòng đúng mục đích, thanh toán đầy đủ và đúng hạn, giữ gìn tài sản, vệ sinh, an ninh trật tự và phòng cháy chữa cháy.</p>
    ${
      termsHtml
        ? `<div class="custom-terms"><p class="indent"><strong>3.3. Thỏa thuận cụ thể khác:</strong></p><div class="terms-box">${termsHtml}</div></div>`
        : ''
    }

    <p class="article-title">Điều 4. Hiệu lực hợp đồng</p>
    <p class="indent">
      Hợp đồng này có hiệu lực kể từ ngày ký và được lập thành 02 (hai) bản có giá trị pháp lý như nhau, mỗi bên giữ 01 (một) bản để thực hiện.
    </p>

    <table class="sign-table">
      <tr>
        <td>
          <div class="sign-title">BÊN CHO THUÊ (BÊN A)</div>
          <div class="sign-sub">(Ký, ghi rõ họ tên)</div>
          <div class="sign-space"></div>
        </td>
        <td>
          <div class="sign-title">BÊN THUÊ (BÊN B)</div>
          <div class="sign-sub">(Ký, ghi rõ họ tên)</div>
          <div class="sign-space"></div>
        </td>
      </tr>
    </table>
  `;
};

const SHARED_STYLES = `
  body {
    font-family: 'Times New Roman', Times, serif;
    font-size: 13pt;
    line-height: 1.5;
    color: #000000;
    margin: 0;
  }
  .doc-header {
    text-align: center;
    margin-bottom: 14pt;
  }
  .quoc-hieu {
    font-size: 13pt;
    font-weight: bold;
    text-transform: uppercase;
  }
  .tieu-ngu {
    font-size: 13pt;
    font-weight: bold;
    margin-top: 2pt;
    margin-bottom: 14pt;
  }
  .tieu-ngu span {
    display: inline-block;
    border-bottom: 1pt solid #000000;
    padding-bottom: 2pt;
  }
  .doc-title {
    font-size: 15pt;
    font-weight: bold;
    text-transform: uppercase;
    margin: 8pt 0 6pt 0;
  }
  .legal-basis {
    margin-bottom: 8pt;
  }
  .legal-basis p {
    margin: 2pt 0;
    font-size: 13pt;
  }
  p {
    margin: 4pt 0;
    text-align: justify;
  }
  p.indent {
    text-indent: 20pt;
  }
  .party-block {
    margin-top: 8pt;
  }
  .party-title {
    font-weight: bold;
    text-transform: uppercase;
    margin-top: 6pt;
  }
  .article-title {
    font-weight: bold;
    margin-top: 10pt;
    margin-bottom: 4pt;
  }
  .terms-box {
    margin-left: 20pt;
  }
  .terms-box h1, .terms-box h2, .terms-box h3 {
    font-size: 13pt;
    font-weight: bold;
    margin: 6pt 0 3pt 0;
  }
  .terms-box p {
    text-indent: 0;
    margin: 3pt 0;
  }
  .terms-box ul, .terms-box ol {
    margin: 4pt 0 4pt 18pt;
    padding: 0;
  }
  table.sign-table {
    width: 100%;
    border-collapse: collapse;
    margin-top: 24pt;
    page-break-inside: avoid;
  }
  table.sign-table td {
    width: 50%;
    text-align: center;
    vertical-align: top;
    border: none;
  }
  .sign-title {
    font-weight: bold;
    text-transform: uppercase;
  }
  .sign-sub {
    font-style: italic;
    font-size: 12pt;
  }
  .sign-space {
    height: 65pt;
  }
`;

export const printContractPdf = (contract: PrintableContractData): void => {
  const existingFrame = document.getElementById('roomi-contract-print-frame');
  if (existingFrame) {
    existingFrame.remove();
  }

  const iframe = document.createElement('iframe');
  iframe.id = 'roomi-contract-print-frame';
  iframe.style.position = 'fixed';
  iframe.style.right = '0';
  iframe.style.bottom = '0';
  iframe.style.width = '0';
  iframe.style.height = '0';
  iframe.style.border = '0';
  iframe.style.opacity = '0';
  iframe.style.pointerEvents = 'none';
  document.body.appendChild(iframe);

  const frameWindow = iframe.contentWindow;
  if (!frameWindow) {
    iframe.remove();
    message.error('Không thể khởi tạo khung in hợp đồng.');
    return;
  }

  const body = buildStandardContractBody(contract);
  const html = `<!DOCTYPE html>
<html lang="vi">
<head>
  <meta charset="utf-8" />
  <title>Hợp đồng thuê phòng trọ</title>
  <style>
    /* margin: 0 trên @page để trình duyệt không in header/footer ngày giờ và URL */
    @page {
      size: A4 portrait;
      margin: 0;
    }
    ${SHARED_STYLES}
    body {
      background: #ffffff;
    }
    .page-sheet {
      padding: 20mm 15mm 20mm 30mm;
      box-shadow: none;
    }
  </style>
</head>
<body>
  <div class="page-sheet">
    ${body}
  </div>
</body>
</html>`;

  const cleanup = () => {
    setTimeout(() => {
      if (iframe.parentNode) {
        iframe.parentNode.removeChild(iframe);
      }
    }, 300);
  };

  frameWindow.onafterprint = cleanup;
  frameWindow.document.open();
  frameWindow.document.write(html);
  frameWindow.document.close();

  setTimeout(() => {
    try {
      frameWindow.focus();
      frameWindow.print();
    } catch {
      cleanup();
    }
  }, 150);

  // Fallback dọn iframe nếu trình duyệt không kích hoạt onafterprint
  setTimeout(cleanup, 60000);
};

export const downloadContractWord = (contract: PrintableContractData): void => {
  const body = buildStandardContractBody(contract);
  const wordHtml = `<html xmlns:o="urn:schemas-microsoft-com:office:office"
  xmlns:w="urn:schemas-microsoft-com:office:word"
  xmlns="http://www.w3.org/TR/REC-html40">
<head>
  <meta charset="utf-8" />
  <title>Hợp đồng thuê phòng trọ</title>
  <!--[if gte mso 9]>
  <xml>
    <w:WordDocument>
      <w:View>Print</w:View>
      <w:Zoom>100</w:Zoom>
      <w:DoNotOptimizeForBrowser/>
    </w:WordDocument>
  </xml>
  <![endif]-->
  <style>
    @page WordSection1 {
      size: 595.3pt 841.9pt;
      margin: 56.7pt 42.5pt 56.7pt 85.0pt;
    }
    div.WordSection1 {
      page: WordSection1;
    }
    ${SHARED_STYLES}
  </style>
</head>
<body>
  <div class="WordSection1">
    ${body}
  </div>
</body>
</html>`;

  const blob = new Blob(['\ufeff', wordHtml], {
    type: 'application/msword;charset=utf-8',
  });
  const url = URL.createObjectURL(blob);
  const link = document.createElement('a');
  link.href = url;
  link.download = 'Hop_dong_thue_phong_tro.doc';
  document.body.appendChild(link);
  link.click();
  document.body.removeChild(link);
  URL.revokeObjectURL(url);
};
