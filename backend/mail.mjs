import tls from 'node:tls';

// SMTP over TLS (usually port 465). Credentials are supplied only via environment.
export function configuredMailer(env = process.env) {
  if (!env.SMTP_HOST || !env.SMTP_USER || !env.SMTP_PASSWORD || !env.SMTP_FROM) return null;
  return async (to, resetUrl) => {
    if (/[\r\n]/.test(to + env.SMTP_FROM)) throw new Error('Invalid email header');
    const socket = tls.connect({ host: env.SMTP_HOST, port: Number(env.SMTP_PORT || 465), servername: env.SMTP_HOST });
    socket.setTimeout(15000, () => socket.destroy(new Error('SMTP timeout')));
    let buffer = '', pending = [], ready = [], failure;
    socket.setEncoding('utf8');
    socket.on('data', chunk => {
      buffer += chunk;
      let pos;
      while ((pos = buffer.indexOf('\r\n')) >= 0) {
        const line = buffer.slice(0, pos); buffer = buffer.slice(pos + 2);
        if (/^\d{3} /.test(line)) {
          if (pending.length) pending.shift().resolve(line); else ready.push(line);
        }
      }
    });
    socket.on('error', error => { failure = error; pending.splice(0).forEach(p => p.reject(error)); });
    socket.on('close', () => { failure ||= new Error('SMTP disconnected'); pending.splice(0).forEach(p => p.reject(failure)); });
    const response = () => failure ? Promise.reject(failure) : ready.length ? Promise.resolve(ready.shift()) : new Promise((resolve, reject) => pending.push({ resolve, reject }));
    const expect = async (code, command) => {
      if (command) socket.write(command + '\r\n');
      const line = await response();
      if (!line.startsWith(String(code))) throw new Error('SMTP delivery rejected');
    };
    try {
      await expect(220); await expect(250, 'EHLO costudy.local'); await expect(334, 'AUTH LOGIN');
      await expect(334, Buffer.from(env.SMTP_USER).toString('base64'));
      await expect(235, Buffer.from(env.SMTP_PASSWORD).toString('base64'));
      await expect(250, `MAIL FROM:<${env.SMTP_FROM}>`); await expect(250, `RCPT TO:<${to}>`); await expect(354, 'DATA');
      await expect(250, `From: ${env.SMTP_FROM}\r\nTo: ${to}\r\nSubject: Co-Study password reset\r\nContent-Type: text/plain; charset=utf-8\r\n\r\nOpen this link within 30 minutes to reset your password:\r\n${resetUrl}\r\n\r\nIf you did not request this, ignore this message.\r\n.`);
      socket.write('QUIT\r\n');
    } finally { socket.end(); }
  };
}
