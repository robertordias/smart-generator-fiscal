import { useInvoiceSelectionController } from "../../controllers/InvoiceSelectionController.js";
import { useInvoiceEditorController } from "../../controllers/NewDraftController.js";
import { Link } from 'react-router-dom';
import { Alert, Box, Button, Checkbox, Chip, Dialog, DialogActions, DialogContent, DialogTitle, FormControlLabel, IconButton, MenuItem, Paper, Step, StepLabel, Stepper, Table, TableBody, TableCell, TableContainer, TableHead, TableRow, TextField, Typography } from '@mui/material';
import AddRounded from '@mui/icons-material/AddRounded';
import DeleteOutlineRounded from '@mui/icons-material/DeleteOutlineRounded';
import CheckRounded from '@mui/icons-material/CheckRounded';
import { cnpj, date, money } from "../../utils/formatters.js";
import { decimal, payments, subtotal, taxFields } from "../../domain/invoiceCalculations.js";
import { DraftDetails, EmptyState, ErrorBox, FieldValue, Loading, PageHeading } from "../components/Common.jsx";
import RecipientEditor from "../components/RecipientEditor.jsx";
import MunicipalityPicker from "../components/MunicipalityPicker.jsx";
import FiscalSetupDialog from "../components/FiscalSetupDialog.jsx";
import ApproximateTaxes from "../components/ApproximateTaxes.jsx";
export default function NewDraft() {
  const {
    issuerId,
    prefix
  } = useInvoiceSelectionController();
  return <InvoiceEditor key={`${prefix}${issuerId || 'none'}`} storageKey={`${prefix}${issuerId || 'none'}`} />;
}
function InvoiceEditor({
  storageKey
}) {
  const {
    draftStorage,
    storedForm,
    companies,
    issuerId,
    setIssuerId,
    selectedIssuer,
    isManager,
    step,
    setStep,
    competence,
    setCompetence,
    variantName,
    setVariantName,
    services,
    policy,
    recipients,
    config,
    profile,
    proxy,
    recipientId,
    recipient,
    setRecipient,
    editor,
    setEditor,
    items,
    setItems,
    quantity,
    setQuantity,
    unitPrice,
    setUnitPrice,
    manual,
    setManual,
    setDescription,
    reason,
    setReason,
    paymentMethod,
    setPaymentMethod,
    dueDate,
    setDueDate,
    discount,
    setDiscount,
    discountType,
    setDiscountType,
    complement,
    setComplement,
    serviceMunicipality,
    setServiceMunicipality,
    useIssuerMunicipality,
    setUseIssuerMunicipality,
    municipalServiceCode,
    setMunicipalServiceCode,
    taxes,
    cst,
    setCst,
    approxMode,
    setApproxMode,
    approx,
    setApprox,
    error,
    busy,
    outcome,
    details,
    setDetails,
    confirm,
    setConfirm,
    typed,
    setTyped,
    setupOpen,
    setSetupOpen,
    values,
    totals,
    resolvedDescription,
    changedTaxes,
    missingSetup,
    chooseRecipient,
    taxChange,
    addItem,
    save,
    generate,
    next,
    restart,
    cancelFilling
  } = useInvoiceEditorController({
    storageKey
  });
  if (storedForm.pendingEmission && !outcome) return <><PageHeading title="Retomar emissão" subtitle="Uma DPS já foi preparada. Consulte o resultado antes de emitir novamente." /><ErrorBox error={error} /><Button component={Link} to={`/notas-fiscais?note=${storedForm.pendingEmission.noteId}`}>Acompanhar nota</Button><Button onClick={cancelFilling}>Cancelar preenchimento</Button>{!error && <Loading />}</>;
  if (outcome) {
    const note = outcome.note;
    const authorized = note?.status === 'AUTHORIZED';
    return <><PageHeading title={outcome.kind === 'draft' ? 'Rascunho preparado' : authorized ? 'Nota fiscal autorizada' : 'Acompanhar emissão'} subtitle={outcome.kind === 'draft' ? 'Documento, tomador, serviços e condições preservados.' : 'A situação fiscal é confirmada pela resposta do Emissor Nacional.'} /><ErrorBox error={error} /><Paper variant="outlined" className="success-panel"><CheckRounded color="primary" sx={{
          fontSize: 44
        }} /><Typography variant="h5" sx={{
          my: 2
        }}>{outcome.kind === 'draft' ? 'Tudo salvo com sucesso.' : authorized ? `NFS-e ${note.officialNumber} autorizada` : 'Consulte a situação antes de tentar outra emissão.'}</Typography><Typography color="text.secondary">{selectedIssuer?.name} · {date(outcome.draft.competence)}</Typography><Typography variant="h4" sx={{
          my: 3
        }}>{money(outcome.draft.amount)}</Typography><Alert severity={authorized ? 'success' : 'info'} sx={{
          textAlign: 'left'
        }}>{outcome.kind === 'draft' ? 'Este é um rascunho sem validade fiscal. A transmissão precisa ser confirmada.' : note?.lastMessage || 'A DPS foi preparada. Acompanhe a confirmação na tela de notas fiscais.'}</Alert><div className="success-actions"><Button variant="outlined" onClick={() => setDetails(true)}>Ver detalhes</Button>{note ? <Button variant="contained" component={Link} to={`/notas-fiscais?note=${note.id}`}>Acompanhar nota</Button> : <><Button component={Link} to="/rascunhos">Ir para rascunhos</Button><Button variant="contained" component={Link} to={`/notas-fiscais?draft=${outcome.draft.id}`}>Preparar emissão nacional</Button></>}{authorized && <Button component="a" href={note.consultationUrl} target="_blank" rel="noopener noreferrer">Abrir DANFSe oficial</Button>}<Button onClick={restart}>Preparar outra nota</Button></div></Paper><DraftDetails draft={details ? outcome.draft : null} onClose={() => setDetails(false)} issuerName={selectedIssuer?.name} /></>;
  }
  return <><PageHeading title="Emitir nota" subtitle="Documento e destinatário, serviços, pagamento e emissão em um único fluxo." action={<Box sx={{
      display: 'flex',
      gap: 1,
      flexWrap: 'wrap'
    }}>{isManager && <Button variant="outlined" disabled={busy || !issuerId} onClick={() => setSetupOpen(true)}>Configurar emissão</Button>}<Button variant="outlined" disabled={busy || !items.length} onClick={() => save(false)}>Salvar rascunho</Button></Box>} />
    {config.data && <Alert severity={config.data.environment === 'PRODUCAO' ? 'warning' : 'info'} sx={{
      mb: 3
    }}>NFS-e Nacional · <strong>{config.data.environment === 'PRODUCAO' ? 'PRODUÇÃO' : 'HOMOLOGAÇÃO — sem validade fiscal'}</strong> · {selectedIssuer?.name || 'Selecione o emitente'}</Alert>}
    {profile.data && proxy.data && <Chip sx={{
      mb: 2
    }} color="success" variant="outlined" label="Configuração salva para este prestador" />}
    {draftStorage.storageError && <Alert severity="warning" sx={{
      mb: 2
    }}>{draftStorage.storageError}</Alert>}
    {draftStorage.restored && <Alert severity="info" sx={{
      mb: 2
    }}>Preenchimento recuperado deste navegador. Revise os dados antes de emitir.</Alert>}
    <ErrorBox error={companies.error || config.error} onRetry={() => {
      companies.reload();
      config.reload();
    }} />
    {companies.loading ? <Loading /> : !companies.data?.length ? <Paper variant="outlined"><EmptyState title="Cadastre o emitente" description="Uma empresa e seus padrões fiscais são necessários para preparar a nota." action={<Button component={Link} to="/empresas">Ir para empresas</Button>} /></Paper> : <div className="editor-layout invoice-layout"><Paper variant="outlined" component="form" onSubmit={next} className="draft-editor"><Stepper activeStep={step} alternativeLabel sx={{
          mb: 4
        }}>{['Documento e destinatário', 'Serviços', 'Pagamento e emissão'].map(label => <Step key={label}><StepLabel>{label}</StepLabel></Step>)}</Stepper><ErrorBox error={error} /><Typography variant="caption" color="text.secondary" display="block" sx={{
          mb: 2
        }}><Box component="span" sx={{
            color: 'primary.main',
            fontWeight: 700
          }}>*</Box> Campos obrigatórios. Os demais campos são opcionais.</Typography>
      {step === 0 && <><Typography variant="h6" sx={{
            mb: 2
          }}>Documento</Typography><div className="field-grid"><TextField select required label="Empresa emitente" value={issuerId} onChange={e => setIssuerId(e.target.value)} disabled={busy}><MenuItem value="">Selecione uma empresa</MenuItem>{companies.data.map(company => <MenuItem key={company.id} value={company.id}>{company.name}</MenuItem>)}</TextField><TextField required type="date" label="Competência" value={competence} onChange={e => setCompetence(e.target.value)} slotProps={{
              inputLabel: {
                shrink: true
              }
            }} /><TextField label="Tipo de documento" value="NFS-e · Nota Fiscal de Serviço" slotProps={{
              input: {
                readOnly: true
              }
            }} /><TextField label="Natureza da operação" value="Prestação de serviços" slotProps={{
              input: {
                readOnly: true
              }
            }} /></div>
        <Typography variant="h6" sx={{
            mt: 4,
            mb: 2
          }}>Tomador e destinatário</Typography><ErrorBox error={recipients.error} onRetry={recipients.reload} /><div className="field-grid"><TextField select label="Tomador cadastrado" value={recipientId} slotProps={{
              inputLabel: {
                shrink: true
              },
              select: {
                displayEmpty: true
              }
            }} onChange={e => chooseRecipient(recipients.data?.find(row => row.id === e.target.value))}><MenuItem value="">Informar manualmente</MenuItem>{recipients.data?.map(row => <MenuItem key={row.id} value={row.id}>{row.values.name} · {row.values.taxId}</MenuItem>)}</TextField><Button disabled={!issuerId} variant="outlined" startIcon={<AddRounded />} onClick={() => setEditor(true)}>{recipientId ? 'Editar cadastro do tomador' : 'Cadastrar cliente'}</Button><TextField required label="CPF/CNPJ do tomador" value={recipient.taxId} onChange={e => setRecipient(r => ({
              ...r,
              taxId: e.target.value.replace(/\D/g, '').slice(0, 14)
            }))} slotProps={{
              htmlInput: {
                pattern: '[0-9]{11}|[0-9]{14}'
              }
            }} /><TextField required label="Nome / razão social do tomador" value={recipient.name} onChange={e => setRecipient(r => ({
              ...r,
              name: e.target.value
            }))} slotProps={{
              htmlInput: {
                maxLength: 150
              }
            }} /><TextField type="email" label="E-mail do tomador" value={recipient.email} onChange={e => setRecipient(r => ({
              ...r,
              email: e.target.value
            }))} slotProps={{
              htmlInput: {
                maxLength: 80
              }
            }} /><Box><MunicipalityPicker value={useIssuerMunicipality ? selectedIssuer?.municipality || '' : serviceMunicipality} onChange={setServiceMunicipality} required={!useIssuerMunicipality} disabled={busy || useIssuerMunicipality} /><FormControlLabel sx={{
                mt: 1
              }} label="Usar município do prestador" control={<Checkbox checked={useIssuerMunicipality} disabled={busy} onChange={e => setUseIssuerMunicipality(e.target.checked)} />} /></Box></div>
        {recipientId && <Alert severity={recipients.data?.find(row => row.id === recipientId)?.values.address ? 'success' : 'info'} sx={{
            mt: 2
          }}>{recipients.data?.find(row => row.id === recipientId)?.values.address ? 'Endereço preenchido automaticamente a partir do cadastro do tomador. Revise os dados antes de emitir.' : 'Este tomador ainda não tem endereço completo no cadastro. Preencha os campos abaixo; use Editar cadastro do tomador para salvá-los nas próximas emissões.'}</Alert>}
        <FormControlLabel label="Informar endereço do tomador" control={<Checkbox checked={!!recipient.address} onChange={e => setRecipient(r => ({
            ...r,
            address: e.target.checked ? {
              municipality: '',
              zip: '',
              street: '',
              number: '',
              neighborhood: ''
            } : null
          }))} />} />{recipient.address && <div className="field-grid">{[['municipality', 'Município IBGE', 7], ['zip', 'CEP', 8], ['street', 'Logradouro', 255], ['number', 'Número', 60], ['neighborhood', 'Bairro', 60]].map(([key, label, maxLength]) => <TextField key={key} required label={label} value={recipient.address[key]} onChange={e => setRecipient(r => ({
              ...r,
              address: {
                ...r.address,
                [key]: e.target.value
              }
            }))} slotProps={{
              htmlInput: {
                maxLength,
                ...(['municipality', 'zip'].includes(key) ? {
                  pattern: `[0-9]{${maxLength}}`
                } : {})
              }
            }} />)}</div>}
      </>}
      {step === 1 && <><Typography variant="h6" sx={{
            mb: 2
          }}>Serviços prestados</Typography><ErrorBox error={services.error || policy.error} onRetry={() => {
            services.reload();
            policy.reload();
          }} /><TextField select required label="Serviço / variação" value={variantName} disabled={!!items.length} onChange={e => setVariantName(e.target.value)} helperText="Itens da mesma nota compartilham códigos e tratamento fiscal. Remova os itens para trocar a variação.">{(variantName === 'Padrão' || services.data?.some(s => s.values.variantName === 'Padrão')) && <MenuItem value="Padrão">Padrão</MenuItem>}{services.data?.filter(s => s.values.variantName !== 'Padrão').map(s => <MenuItem key={s.id} value={s.values.variantName}>{s.values.variantName} · {s.values.issWithheld ? 'com' : 'sem'} retenção de ISS</MenuItem>)}</TextField><Box sx={{
            display: 'flex',
            gap: 1,
            flexWrap: 'wrap',
            my: 2
          }}><Chip size="small" label={`LC 116: ${values?.lc116 || '—'}`} /><Chip size="small" label={`Nacional: ${values?.nationalService || '—'}`} /><Chip size="small" label={`NBS: ${values?.nbs || '—'}`} /></Box><div className="field-grid"><TextField required={!items.length} label="Quantidade" type="number" value={quantity} onChange={e => setQuantity(e.target.value)} slotProps={{
              htmlInput: {
                min: .0001,
                max: 999999999,
                step: .0001
              }
            }} /><TextField required={!items.length} label="Valor unitário (R$)" type="number" value={unitPrice} onChange={e => setUnitPrice(e.target.value)} slotProps={{
              htmlInput: {
                min: .01,
                max: 999999999999,
                step: .01
              }
            }} /></div><Button sx={{
            my: 2
          }} variant="outlined" startIcon={<AddRounded />} disabled={!values || policy.loading} onClick={addItem}>Adicionar serviço</Button><TableContainer><Table size="small" aria-label="Serviços da nota"><TableHead><TableRow><TableCell>Descrição</TableCell><TableCell>Quantidade</TableCell><TableCell>Valor unitário</TableCell><TableCell>Total</TableCell><TableCell /></TableRow></TableHead><TableBody>{items.map((item, index) => <TableRow key={index}><TableCell>{resolvedDescription}</TableCell><TableCell>{item.quantity}</TableCell><TableCell>{money(item.unitPrice)}</TableCell><TableCell>{money(decimal(subtotal(item)))}</TableCell><TableCell><IconButton aria-label={`Remover serviço ${index + 1}`} onClick={() => setItems(current => current.filter((_, i) => i !== index))}><DeleteOutlineRounded /></IconButton></TableCell></TableRow>)}</TableBody></Table></TableContainer><TextField required label="Descrição" multiline minRows={3} value={resolvedDescription} onChange={e => setDescription(e.target.value)} slotProps={{
            input: {
              readOnly: !manual
            },
            htmlInput: {
              maxLength: 1600
            }
          }} sx={{
            mt: 3
          }} /><FormControlLabel label="Ajustar descrição para este documento" control={<Checkbox checked={manual} onChange={e => {
            setManual(e.target.checked);
            setDescription(values?.description || '');
          }} />} /><TextField label="Código tributário municipal (3 dígitos)" helperText="Informe o desdobramento municipal: por exemplo, para um serviço terminado em .001, use 001." value={municipalServiceCode} onChange={e => setMunicipalServiceCode(e.target.value.replace(/\D/g, '').slice(0, 3))} slotProps={{
            htmlInput: {
              pattern: '[0-9]{3}|'
            }
          }} sx={{
            mt: 2
          }} /></>}
      {step === 2 && <><Typography variant="h6" sx={{
            mb: 2
          }}>Pagamento e complementos</Typography><div className="field-grid"><TextField select label="Forma de pagamento" value={paymentMethod} onChange={e => setPaymentMethod(e.target.value)}>{payments.map(([value, label]) => <MenuItem key={value} value={value}>{label}</MenuItem>)}</TextField><TextField type="date" label="Vencimento" value={dueDate} onChange={e => setDueDate(e.target.value)} slotProps={{
              inputLabel: {
                shrink: true
              }
            }} /><TextField select label="Tipo de desconto" value={discountType} onChange={e => setDiscountType(e.target.value)}><MenuItem value="UNCONDITIONAL">Incondicionado</MenuItem><MenuItem value="CONDITIONAL">Condicionado</MenuItem></TextField><TextField type="number" label="Desconto total (R$)" value={discount} onChange={e => setDiscount(e.target.value)} slotProps={{
              htmlInput: {
                min: 0,
                max: Number(totals.gross),
                step: .01
              }
            }} /></div><TextField label="Informações complementares" multiline minRows={3} value={complement} onChange={e => setComplement(e.target.value)} slotProps={{
            htmlInput: {
              maxLength: 1700
            }
          }} sx={{
            mt: 3
          }} />
        {taxes.iss.enabled && !recipient.address && <Alert severity="warning" sx={{
            mt: 3
          }}>O ISS está retido: informe o endereço do tomador na etapa Documento e destinatário antes de emitir.</Alert>}<Typography variant="h6" sx={{
            mt: 4,
            mb: 1
          }}>Retenções e deduções</Typography><Typography variant="body2" color="text.secondary" sx={{
            mb: 2
          }}>Padrões do emitente preenchidos automaticamente. Confirme a incidência e a base de cada retenção. Deduções especiais são tratadas no fluxo avançado de DPS.</Typography><TableContainer><Table size="small" aria-label="Retenções da nota"><TableHead><TableRow><TableCell>Reter / tributo</TableCell><TableCell>Alíquota (%)</TableCell><TableCell>Base (R$)</TableCell><TableCell>Valor retido</TableCell></TableRow></TableHead><TableBody>{taxFields.map(([key, label]) => <TableRow key={key}><TableCell><FormControlLabel label={label} control={<Checkbox checked={taxes[key].enabled} onChange={e => taxChange(key, 'enabled', e.target.checked)} />} /></TableCell><TableCell><TextField required={taxes[key].enabled || key === 'iss'} label={`Alíquota ${key.toUpperCase()} (%)`} type="number" value={taxes[key].rate} disabled={!taxes[key].enabled && key !== 'iss'} onChange={e => taxChange(key, 'rate', e.target.value)} slotProps={{
                      htmlInput: {
                        min: taxes[key].enabled ? .01 : 0,
                        max: 100,
                        step: .01
                      }
                    }} sx={{
                      minWidth: 115
                    }} /></TableCell><TableCell><TextField required={taxes[key].enabled} label={`Base ${key.toUpperCase()} (R$)`} type="number" value={taxes[key].base} disabled={!taxes[key].enabled} onChange={e => taxChange(key, 'base', e.target.value)} slotProps={{
                      input: {
                        readOnly: key === 'iss'
                      },
                      htmlInput: {
                        min: 0,
                        max: Number(totals.gross),
                        step: .01
                      }
                    }} sx={{
                      minWidth: 135
                    }} /></TableCell><TableCell sx={{
                    whiteSpace: 'nowrap'
                  }}>{money(totals.taxes[key])}</TableCell></TableRow>)}</TableBody></Table></TableContainer>
        {(taxes.pis.enabled || taxes.cofins.enabled) && <TextField select required label="CST PIS/COFINS" value={cst} onChange={e => setCst(e.target.value)} sx={{
            mt: 2
          }}>{['00', '01', '02', '04', '05', '06', '07', '08', '09', '49', '99'].map(value => <MenuItem key={value} value={value}>{value}</MenuItem>)}</TextField>}
        <ApproximateTaxes mode={approxMode} onMode={setApproxMode} values={approx} onValues={setApprox} required={false} />
        {missingSetup && <Alert severity="info" sx={{
            mt: 3
          }} action={<Button onClick={() => setSetupOpen(true)}>Configurar</Button>}>{missingSetup.message} Você pode revisar e salvar o rascunho. A transmissão será liberada após configurar as pendências.</Alert>}
      </>}
      {(manual || changedTaxes) && step > 0 && <TextField required label="Justificativa das alterações" value={reason} onChange={e => setReason(e.target.value)} helperText="Alterações no padrão valem somente para este documento." slotProps={{
          htmlInput: {
            maxLength: 300
          }
        }} sx={{
          mt: 3
        }} />}
      <div className="form-actions"><Button color="secondary" disabled={busy} onClick={cancelFilling}>Cancelar preenchimento</Button>{step > 0 && <Button color="secondary" disabled={busy} onClick={() => setStep(value => value - 1)}>Voltar</Button>}<Button type="submit" variant="contained" disabled={busy}>{busy ? 'Salvando…' : step === 0 ? 'Continuar para serviços' : step === 1 ? 'Continuar para pagamento' : isManager ? 'Revisar emissão' : 'Salvar rascunho'}</Button></div>
    </Paper><aside><Paper variant="outlined" className="draft-preview invoice-summary"><Typography variant="h6" sx={{
            mb: 2
          }}>Resumo da nota</Typography><Typography variant="body2" fontWeight={600}>{selectedIssuer?.name || 'Selecione o emitente'}</Typography><Typography variant="caption" color="text.secondary">{recipient.name || 'Tomador não informado'}</Typography><div className="preview-tax-list"><div><span>Serviços ({items.length})</span><strong>{money(totals.gross)}</strong></div><div><span>Descontos</span><strong>{money(totals.discount)}</strong></div><div><span>Valor da nota</span><strong>{money(totals.total)}</strong></div><div><span>Retenções selecionadas</span><strong>{money(totals.retained)}</strong></div><div><span>Líquido estimado</span><strong>{money(totals.net)}</strong></div></div><Typography variant="caption" color="text.secondary">Estimativa comercial com as bases e retenções selecionadas. O valor fiscal definitivo vem da autorização da NFS-e.</Typography>{values && <Box sx={{
            mt: 3
          }}><FieldValue label="Serviço / variação">{values.variantName}</FieldValue><FieldValue label="NBS">{values.nbs || '—'}</FieldValue><Typography variant="caption" color="text.secondary">Versão {policy.data.version} · {date(values.effectiveFrom)}</Typography></Box>}</Paper></aside></div>}
    {editor && <RecipientEditor issuerId={issuerId} initial={{
      id: recipientId || undefined,
      values: recipient
    }} onClose={() => setEditor(false)} onSaved={saved => {
      chooseRecipient(saved);
      recipients.reload();
      setEditor(false);
    }} />}
    <Dialog open={!!confirm} fullWidth maxWidth="sm" onClose={() => !busy && setConfirm(null)}><form onSubmit={generate}><DialogTitle>Confirmar geração da nota</DialogTitle><DialogContent><ErrorBox error={error} />{missingSetup && <Alert severity="warning" sx={{
            mb: 2
          }} action={<Button onClick={() => setSetupOpen(true)}>Configurar</Button>}>{missingSetup.message} A revisão foi salva como rascunho. Resolva as pendências antes de transmitir.</Alert>}<Alert severity={config.data?.environment === 'PRODUCAO' ? 'warning' : 'info'} sx={{
            mb: 3
          }}>A nota será assinada e transmitida em <strong>{config.data?.environment === 'PRODUCAO' ? 'PRODUÇÃO' : 'HOMOLOGAÇÃO, sem validade fiscal'}</strong>.</Alert><div className="field-grid"><FieldValue label="Emitente">{selectedIssuer?.name} · {cnpj(selectedIssuer?.cnpj)}</FieldValue><FieldValue label="Tomador">{recipient.name}</FieldValue><FieldValue label="Serviços">{money(confirm?.amount)}</FieldValue><FieldValue label="Líquido estimado">{money(confirm?.snapshot.totals?.estimatedNet)}</FieldValue></div><Typography variant="body2" sx={{
            my: 2
          }}>Revise o documento antes de confirmar. Após a transmissão, alterações dependem das regras de cancelamento do Fisco.</Typography><TextField required label="Digite o CNPJ do emitente para confirmar" value={typed} onChange={e => setTyped(e.target.value.replace(/\D/g, '').slice(0, 14))} /></DialogContent><DialogActions sx={{
          p: 3
        }}><Button disabled={busy} onClick={() => setConfirm(null)}>Voltar</Button><Button type="submit" variant="contained" disabled={busy || !!missingSetup || profile.loading || proxy.loading || config.loading || typed !== selectedIssuer?.cnpj}>{busy ? 'Aguardando resposta…' : 'Gerar e transmitir NFS-e'}</Button></DialogActions></form></Dialog>
    {setupOpen && <FiscalSetupDialog issuerId={issuerId} onClose={() => setSetupOpen(false)} onConfigured={() => {
      profile.reload();
      proxy.reload();
      config.reload();
    }} />}
  </>;
}
